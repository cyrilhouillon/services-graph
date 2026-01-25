package com.servicesgraph.core.analysis;

import com.servicesgraph.annotations.UseCase;
import com.servicesgraph.core.model.Edge;
import com.servicesgraph.core.model.Node;
import com.servicesgraph.core.model.NodeType;
import org.objectweb.asm.AnnotationVisitor;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.Handle;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Analyzes a single Java class bytecode to extract method nodes and call edges.
 *
 * <p>This class uses ASM to parse compiled Java bytecode and builds a partial
 * call graph for the analyzed class. It extracts:</p>
 * <ul>
 *   <li>All methods declared in the class (as {@link Node} objects)</li>
 *   <li>All method invocations within each method (as {@link Edge} objects)</li>
 * </ul>
 *
 * <h2>Usage</h2>
 * <pre>{@code
 * ClassAnalyzer analyzer = new ClassAnalyzer();
 * ClassAnalyzer.Result result = analyzer.analyze(bytecode);
 *
 * // Get extracted information
 * String className = result.getClassName();
 * List<Node> methods = result.getNodes();
 * List<Edge> calls = result.getEdges();
 * }</pre>
 *
 * <h2>ASM Configuration</h2>
 * <p>Uses ASM 9 API with performance flags:</p>
 * <ul>
 *   <li>{@code SKIP_DEBUG} - Skips debug information (line numbers, local variables)</li>
 *   <li>{@code SKIP_FRAMES} - Skips stack map frames</li>
 * </ul>
 *
 * <h2>Thread Safety</h2>
 * <p><strong>This class is NOT thread-safe.</strong> Each thread should use its own
 * instance of ClassAnalyzer, or external synchronization must be applied.</p>
 *
 * @see Node
 * @see Edge
 * @see BytecodeAnalyzer
 */
public class ClassAnalyzer {

    private static final Logger log = LoggerFactory.getLogger(ClassAnalyzer.class);

    /**
     * Performance flags for ClassReader.
     * SKIP_DEBUG: Skip line numbers and local variable names (not needed for call graph).
     * SKIP_FRAMES: Skip StackMapFrame verification (not needed for analysis).
     * DO NOT use SKIP_CODE - we need method bodies for call detection!
     */
    private static final int PARSE_FLAGS = ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES;

    /**
     * Annotation descriptor for @UseCase.
     */
    private static final String USECASE_DESCRIPTOR = "Lcom/servicesgraph/annotations/UseCase;";

    /**
     * Annotation descriptor for @UseCases (repeatable container).
     */
    private static final String USECASES_DESCRIPTOR = "Lcom/servicesgraph/annotations/UseCases;";

    private static boolean isUseCaseAnnotation(String descriptor) {
        return USECASE_DESCRIPTOR.equals(descriptor);
    }

    private static boolean isUseCasesContainerAnnotation(String descriptor) {
        return USECASES_DESCRIPTOR.equals(descriptor);
    }

    /**
     * Creates a new ClassAnalyzer.
     */
    public ClassAnalyzer() {
        // Default constructor
    }

    /**
     * Analyzes bytecode and extracts method nodes and call edges.
     *
     * @param bytecode the compiled class bytecode
     * @return the analysis result containing nodes and edges
     * @throws NullPointerException if bytecode is null
     */
    @UseCase("analyse")
    public Result analyze(byte[] bytecode) {
        Objects.requireNonNull(bytecode, "bytecode must not be null");

        ClassReader classReader = new ClassReader(bytecode);
        ClassAnalyzerVisitor visitor = new ClassAnalyzerVisitor();

        classReader.accept(visitor, PARSE_FLAGS);

        return visitor.getResult();
    }

    /**
     * ASM ClassVisitor implementation that extracts class structure.
     */
    private static class ClassAnalyzerVisitor extends ClassVisitor {

        private String className;
        private final List<Node> nodes = new ArrayList<>();
        private final List<Edge> edges = new ArrayList<>();
        private final List<String> classLevelUseCases = new ArrayList<>();

        ClassAnalyzerVisitor() {
            super(Opcodes.ASM9);
        }

        @Override
        public void visit(int version, int access, String name, String signature,
                          String superName, String[] interfaces) {
            // Convert internal format (com/example/Foo) to canonical (com.example.Foo)
            this.className = name.replace('/', '.');
            log.debug("Analyzing class: {}", this.className);
        }

        @Override
        public AnnotationVisitor visitAnnotation(String descriptor, boolean visible) {
            if (isUseCaseAnnotation(descriptor)) {
                return new UseCaseAnnotationVisitor(classLevelUseCases);
            }
            if (isUseCasesContainerAnnotation(descriptor)) {
                return new UseCasesContainerVisitor(classLevelUseCases);
            }
            return super.visitAnnotation(descriptor, visible);
        }

        @Override
        public MethodVisitor visitMethod(int access, String name, String descriptor,
                                          String signature, String[] exceptions) {
            // Create Node for this method
            String nodeId = Node.createId(className, name, descriptor);
            String label = Node.createHumanReadableLabel(className, name, descriptor);
            Node node = new Node(nodeId, label, className, name, descriptor, NodeType.METHOD);
            nodes.add(node);

            log.debug("  Method: {}.{}{}", className, name, descriptor);

            // Return MethodVisitor to capture calls and annotations for this method
            return new MethodCallVisitor(Opcodes.ASM9, nodeId, edges, node, classLevelUseCases);
        }

        Result getResult() {
            return new Result(className, nodes, edges);
        }
    }

    /**
     * ASM MethodVisitor implementation that captures method invocations and annotations.
     */
    private static class MethodCallVisitor extends MethodVisitor {

        private final String callerNodeId;
        private final List<Edge> edges;
        private final Node node;
        private final List<String> classLevelUseCases;
        private final List<String> methodUseCases = new ArrayList<>();

        MethodCallVisitor(int api, String nodeId, List<Edge> edges,
                          Node node, List<String> classLevelUseCases) {
            super(api);
            this.callerNodeId = nodeId;
            this.edges = edges;
            this.node = node;
            this.classLevelUseCases = classLevelUseCases;
        }

        @Override
        public AnnotationVisitor visitAnnotation(String descriptor, boolean visible) {
            if (isUseCaseAnnotation(descriptor)) {
                return new UseCaseAnnotationVisitor(methodUseCases);
            }
            if (isUseCasesContainerAnnotation(descriptor)) {
                return new UseCasesContainerVisitor(methodUseCases);
            }
            return super.visitAnnotation(descriptor, visible);
        }

        @Override
        public void visitMethodInsn(int opcode, String owner, String name,
                                    String descriptor, boolean isInterface) {
            // Convert internal format to canonical
            String targetClassName = owner.replace('/', '.');

            // Create edge from caller to callee
            String targetNodeId = Node.createId(targetClassName, name, descriptor);
            String edgeId = Edge.createId(callerNodeId, targetNodeId);
            String callType = opcodeToCallType(opcode);

            Edge edge = Edge.builder()
                    .id(edgeId)
                    .source(callerNodeId)
                    .target(targetNodeId)
                    .callType(callType)
                    .build();

            edges.add(edge);

            log.debug("    Call: {} -> {} ({})", callerNodeId, targetNodeId, callType);
        }

        @Override
        public void visitInvokeDynamicInsn(String name, String descriptor,
                                           Handle bootstrapMethodHandle,
                                           Object... bootstrapMethodArguments) {
            // For lambdas and method references, bootstrapMethodArguments[1]
            // is typically a Handle pointing to the actual target method
            if (bootstrapMethodArguments.length > 1 &&
                bootstrapMethodArguments[1] instanceof Handle handle) {

                String targetClassName = handle.getOwner().replace('/', '.');
                String targetMethodName = handle.getName();
                String targetDescriptor = handle.getDesc();

                String targetNodeId = Node.createId(targetClassName, targetMethodName, targetDescriptor);
                String edgeId = Edge.createId(callerNodeId, targetNodeId);

                Edge edge = Edge.builder()
                        .id(edgeId)
                        .source(callerNodeId)
                        .target(targetNodeId)
                        .callType("INVOKEDYNAMIC")
                        .build();

                edges.add(edge);

                log.debug("    InvokeDynamic: {} -> {} (INVOKEDYNAMIC)", callerNodeId, targetNodeId);
            }
        }

        @Override
        public void visitEnd() {
            // Merge class-level and method-level use cases into node
            for (String useCase : classLevelUseCases) {
                node.addUseCase(useCase);
            }
            for (String useCase : methodUseCases) {
                node.addUseCase(useCase);
            }
            // Log summary at debug level (not per-item to avoid performance overhead)
            if (log.isDebugEnabled() && (!classLevelUseCases.isEmpty() || !methodUseCases.isEmpty())) {
                log.debug("    UseCases: {} class-level, {} method-level",
                        classLevelUseCases.size(), methodUseCases.size());
            }
            super.visitEnd();
        }

        /**
         * Converts an ASM opcode to a human-readable call type string.
         *
         * @param opcode the ASM opcode
         * @return the call type string
         */
        private static String opcodeToCallType(int opcode) {
            return switch (opcode) {
                case Opcodes.INVOKEVIRTUAL -> "INVOKEVIRTUAL";
                case Opcodes.INVOKESPECIAL -> "INVOKESPECIAL";
                case Opcodes.INVOKESTATIC -> "INVOKESTATIC";
                case Opcodes.INVOKEINTERFACE -> "INVOKEINTERFACE";
                default -> "UNKNOWN_" + opcode;
            };
        }
    }

    /**
     * ASM AnnotationVisitor that extracts the value from a single @UseCase annotation.
     */
    private static class UseCaseAnnotationVisitor extends AnnotationVisitor {

        private final List<String> useCases;

        UseCaseAnnotationVisitor(List<String> useCases) {
            super(Opcodes.ASM9);
            this.useCases = useCases;
        }

        @Override
        public void visit(String name, Object value) {
            // For @UseCase, "value" attribute contains the use case name
            if ("value".equals(name) && value instanceof String useCaseName) {
                useCases.add(useCaseName);
            }
        }
    }

    /**
     * ASM AnnotationVisitor that extracts values from @UseCases container annotation.
     * This handles the repeatable annotation pattern where multiple @UseCase annotations
     * are wrapped in a @UseCases container.
     */
    private static class UseCasesContainerVisitor extends AnnotationVisitor {

        private final List<String> useCases;

        UseCasesContainerVisitor(List<String> useCases) {
            super(Opcodes.ASM9);
            this.useCases = useCases;
        }

        @Override
        public AnnotationVisitor visitArray(String name) {
            // @UseCases has a "value" array of @UseCase annotations
            if ("value".equals(name)) {
                return new AnnotationVisitor(Opcodes.ASM9) {
                    @Override
                    public AnnotationVisitor visitAnnotation(String name, String descriptor) {
                        // Each element in the array is a @UseCase annotation
                        return new UseCaseAnnotationVisitor(useCases);
                    }
                };
            }
            return super.visitArray(name);
        }
    }

    /**
     * Result of analyzing a single class.
     *
     * <p>Contains all extracted information: class name, method nodes, and call edges.</p>
     */
    public static class Result {

        private final String className;
        private final List<Node> nodes;
        private final List<Edge> edges;

        /**
         * Creates a new Result.
         *
         * @param className the fully qualified class name
         * @param nodes     the method nodes extracted from the class
         * @param edges     the call edges extracted from the class
         */
        public Result(String className, List<Node> nodes, List<Edge> edges) {
            this.className = className;
            this.nodes = Collections.unmodifiableList(new ArrayList<>(nodes));
            this.edges = Collections.unmodifiableList(new ArrayList<>(edges));
        }

        /**
         * Returns the fully qualified class name in canonical format.
         *
         * @return the class name (e.g., "com.example.OrderService")
         */
        public String getClassName() {
            return className;
        }

        /**
         * Returns all method nodes extracted from this class.
         *
         * @return unmodifiable list of nodes
         */
        public List<Node> getNodes() {
            return nodes;
        }

        /**
         * Returns all call edges extracted from this class.
         *
         * <p>Note: Target nodes may not exist in this class - they may be
         * defined in other classes or external libraries.</p>
         *
         * @return unmodifiable list of edges
         */
        public List<Edge> getEdges() {
            return edges;
        }

        /**
         * Returns the number of methods found in this class.
         *
         * @return method count
         */
        public int getMethodCount() {
            return nodes.size();
        }

        /**
         * Returns the number of method calls found in this class.
         *
         * @return call count
         */
        public int getCallCount() {
            return edges.size();
        }

        @Override
        public String toString() {
            return "ClassAnalyzer.Result{" +
                    "className='" + className + '\'' +
                    ", methods=" + nodes.size() +
                    ", calls=" + edges.size() +
                    '}';
        }
    }
}
