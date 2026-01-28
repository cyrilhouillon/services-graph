package com.servicesgraph.core.analysis;

import com.servicesgraph.annotations.UseCase;
import com.servicesgraph.core.model.Edge;
import com.servicesgraph.core.model.Node;
import com.servicesgraph.core.model.NodeType;
import org.objectweb.asm.AnnotationVisitor;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Arrays;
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
 *   <li>{@code SKIP_FRAMES} - Skips stack map frames (not needed for analysis)</li>
 * </ul>
 * <p>Debug information (line numbers, source file) is retained for source mapping (FR4).</p>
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
     * SKIP_FRAMES: Skip StackMapFrame verification (not needed for analysis).
     * DO NOT use SKIP_CODE - we need method bodies for call detection!
     * DO NOT use SKIP_DEBUG - we need line numbers and source file for source mapping (FR4).
     */
    private static final int PARSE_FLAGS = ClassReader.SKIP_FRAMES;

    /**
     * Annotation descriptor for @UseCase.
     */
    private static final String USECASE_DESCRIPTOR = "Lcom/servicesgraph/annotations/UseCase;";

    /**
     * Annotation descriptor for @UseCases (repeatable container).
     */
    private static final String USECASES_DESCRIPTOR = "Lcom/servicesgraph/annotations/UseCases;";

    // Spring stereotype annotation descriptors (class-level)
    private static final String COMPONENT_DESCRIPTOR = "Lorg/springframework/stereotype/Component;";
    private static final String SERVICE_DESCRIPTOR = "Lorg/springframework/stereotype/Service;";
    private static final String REPOSITORY_DESCRIPTOR = "Lorg/springframework/stereotype/Repository;";
    private static final String CONTROLLER_DESCRIPTOR = "Lorg/springframework/stereotype/Controller;";
    private static final String REST_CONTROLLER_DESCRIPTOR = "Lorg/springframework/web/bind/annotation/RestController;";
    private static final String CONFIGURATION_DESCRIPTOR = "Lorg/springframework/context/annotation/Configuration;";

    // Spring/Jakarta/javax injection annotation descriptors (field/constructor-level)
    private static final String AUTOWIRED_DESCRIPTOR = "Lorg/springframework/beans/factory/annotation/Autowired;";
    private static final String INJECT_DESCRIPTOR = "Ljakarta/inject/Inject;";
    private static final String INJECT_JAVAX_DESCRIPTOR = "Ljavax/inject/Inject;";
    private static final String RESOURCE_DESCRIPTOR = "Ljakarta/annotation/Resource;";
    private static final String RESOURCE_JAVAX_DESCRIPTOR = "Ljavax/annotation/Resource;";

    private static boolean isUseCaseAnnotation(String descriptor) {
        return USECASE_DESCRIPTOR.equals(descriptor);
    }

    private static boolean isUseCasesContainerAnnotation(String descriptor) {
        return USECASES_DESCRIPTOR.equals(descriptor);
    }

    private static boolean isSpringComponentAnnotation(String descriptor) {
        return COMPONENT_DESCRIPTOR.equals(descriptor)
                || SERVICE_DESCRIPTOR.equals(descriptor)
                || REPOSITORY_DESCRIPTOR.equals(descriptor)
                || CONTROLLER_DESCRIPTOR.equals(descriptor)
                || REST_CONTROLLER_DESCRIPTOR.equals(descriptor)
                || CONFIGURATION_DESCRIPTOR.equals(descriptor);
    }

    private static boolean isInjectionAnnotation(String descriptor) {
        return AUTOWIRED_DESCRIPTOR.equals(descriptor)
                || INJECT_DESCRIPTOR.equals(descriptor)
                || INJECT_JAVAX_DESCRIPTOR.equals(descriptor)
                || RESOURCE_DESCRIPTOR.equals(descriptor)
                || RESOURCE_JAVAX_DESCRIPTOR.equals(descriptor);
    }

    /**
     * Converts a field type descriptor to a canonical class name.
     * E.g., "Lcom/example/OrderRepository;" becomes "com.example.OrderRepository".
     */
    static String descriptorToClassName(String descriptor) {
        if (descriptor == null) {
            return null;
        }
        if (descriptor.startsWith("L") && descriptor.endsWith(";")) {
            return descriptor.substring(1, descriptor.length() - 1).replace('/', '.');
        }
        return descriptor.replace('/', '.');
    }

    /**
     * Extracts a human-readable annotation type name from a descriptor.
     * E.g., "Lorg/springframework/beans/factory/annotation/Autowired;" becomes "AUTOWIRED".
     */
    private static String annotationDescriptorToType(String descriptor) {
        if (AUTOWIRED_DESCRIPTOR.equals(descriptor)) return "AUTOWIRED";
        if (INJECT_DESCRIPTOR.equals(descriptor) || INJECT_JAVAX_DESCRIPTOR.equals(descriptor)) return "INJECT";
        if (RESOURCE_DESCRIPTOR.equals(descriptor) || RESOURCE_JAVAX_DESCRIPTOR.equals(descriptor)) return "RESOURCE";
        return "UNKNOWN";
    }

    /**
     * Extracts a human-readable Spring component type name from a descriptor.
     */
    private static String componentDescriptorToType(String descriptor) {
        if (COMPONENT_DESCRIPTOR.equals(descriptor)) return "COMPONENT";
        if (SERVICE_DESCRIPTOR.equals(descriptor)) return "SERVICE";
        if (REPOSITORY_DESCRIPTOR.equals(descriptor)) return "REPOSITORY";
        if (CONTROLLER_DESCRIPTOR.equals(descriptor)) return "CONTROLLER";
        if (REST_CONTROLLER_DESCRIPTOR.equals(descriptor)) return "REST_CONTROLLER";
        if (CONFIGURATION_DESCRIPTOR.equals(descriptor)) return "CONFIGURATION";
        return null;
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
        private String superName;
        private List<String> interfaces = List.of();
        private String sourceFile;
        private String springComponentType;
        private final List<Node> nodes = new ArrayList<>();
        private final List<Edge> edges = new ArrayList<>();
        private final List<String> classLevelUseCases = new ArrayList<>();
        private final List<InjectedField> injectedFields = new ArrayList<>();
        private final List<ConstructorInfo> constructors = new ArrayList<>();

        ClassAnalyzerVisitor() {
            super(Opcodes.ASM9);
        }

        @Override
        public void visit(int version, int access, String name, String signature,
                          String superName, String[] interfaces) {
            // Convert internal format (com/example/Foo) to canonical (com.example.Foo)
            this.className = name.replace('/', '.');
            this.superName = superName != null ? superName.replace('/', '.') : null;
            if (interfaces != null && interfaces.length > 0) {
                this.interfaces = Arrays.stream(interfaces)
                        .map(iface -> iface.replace('/', '.'))
                        .toList();
            }
            log.debug("Analyzing class: {}", this.className);
        }

        @Override
        public void visitSource(String source, String debug) {
            this.sourceFile = source;
            if (source == null) {
                log.warn("Class {} has no source file attribute (compiled without debug info?)", className);
            }
        }

        @Override
        public AnnotationVisitor visitAnnotation(String descriptor, boolean visible) {
            if (isUseCaseAnnotation(descriptor)) {
                return new UseCaseAnnotationVisitor(classLevelUseCases);
            }
            if (isUseCasesContainerAnnotation(descriptor)) {
                return new UseCasesContainerVisitor(classLevelUseCases);
            }
            if (isSpringComponentAnnotation(descriptor)) {
                this.springComponentType = componentDescriptorToType(descriptor);
                log.debug("  Spring component: {} ({})", className, springComponentType);
            }
            return super.visitAnnotation(descriptor, visible);
        }

        @Override
        public FieldVisitor visitField(int access, String name, String descriptor,
                                        String signature, Object value) {
            return new FieldVisitor(Opcodes.ASM9) {
                @Override
                public AnnotationVisitor visitAnnotation(String annotDescriptor, boolean visible) {
                    // Only object types (Lcom/example/Foo;) can be injection candidates;
                    // primitive types (I, Z, D, etc.) and arrays are skipped
                    if (isInjectionAnnotation(annotDescriptor) && descriptor.startsWith("L")) {
                        String fieldType = descriptorToClassName(descriptor);
                        String annotationType = annotationDescriptorToType(annotDescriptor);
                        injectedFields.add(new InjectedField(name, fieldType, annotationType));
                        log.debug("  Injected field: {} {} ({})", fieldType, name, annotationType);
                    }
                    return super.visitAnnotation(annotDescriptor, visible);
                }
            };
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

            // Track constructors for constructor injection detection
            boolean isConstructor = "<init>".equals(name);
            ConstructorInfo constructorInfo = null;
            if (isConstructor) {
                constructorInfo = new ConstructorInfo(descriptor);
                constructors.add(constructorInfo);
            }

            // Return MethodVisitor to capture calls, annotations, and line numbers for this method
            return new MethodCallVisitor(Opcodes.ASM9, nodeId, edges, node,
                    classLevelUseCases, sourceFile, constructorInfo);
        }

        Result getResult() {
            // Post-process: detect constructor injection
            resolveConstructorInjection();

            return new Result(className, nodes, edges, superName, interfaces,
                    springComponentType, injectedFields);
        }

        /**
         * Resolves constructor injection based on Spring 4.3+ rules:
         * - Single explicit constructor on Spring component: all params are injected
         * - Multiple constructors: only @Autowired constructor params are injected
         */
        private void resolveConstructorInjection() {
            if (springComponentType == null) {
                return; // Not a Spring component, skip
            }

            // Filter out default no-arg constructors
            List<ConstructorInfo> explicitConstructors = constructors.stream()
                    .filter(c -> !c.isDefaultNoArg())
                    .toList();

            if (explicitConstructors.isEmpty()) {
                return; // Only default constructor
            }

            if (explicitConstructors.size() == 1) {
                // Single constructor: all parameters are auto-injected (Spring 4.3+)
                addConstructorParamsAsInjected(explicitConstructors.get(0));
            } else {
                // Multiple constructors: only @Autowired ones
                for (ConstructorInfo ctor : explicitConstructors) {
                    if (ctor.isAutowired()) {
                        addConstructorParamsAsInjected(ctor);
                    }
                }
            }
        }

        private void addConstructorParamsAsInjected(ConstructorInfo ctor) {
            List<String> paramTypes = ctor.getParameterTypes();
            for (int i = 0; i < paramTypes.size(); i++) {
                String paramType = paramTypes.get(i);
                String fieldName = "ctor$" + i; // Synthetic field name for constructor params
                injectedFields.add(new InjectedField(fieldName, paramType, "CONSTRUCTOR"));
                log.debug("  Constructor-injected param: {} (index {})", paramType, i);
            }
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
        private final String sourceFile;
        private final ConstructorInfo constructorInfo;
        private int firstLineNumber = -1;

        MethodCallVisitor(int api, String nodeId, List<Edge> edges,
                          Node node, List<String> classLevelUseCases, String sourceFile,
                          ConstructorInfo constructorInfo) {
            super(api);
            this.callerNodeId = nodeId;
            this.edges = edges;
            this.node = node;
            this.classLevelUseCases = classLevelUseCases;
            this.sourceFile = sourceFile;
            this.constructorInfo = constructorInfo;
        }

        @Override
        public AnnotationVisitor visitAnnotation(String descriptor, boolean visible) {
            if (isUseCaseAnnotation(descriptor)) {
                return new UseCaseAnnotationVisitor(methodUseCases);
            }
            if (isUseCasesContainerAnnotation(descriptor)) {
                return new UseCasesContainerVisitor(methodUseCases);
            }
            // Detect @Autowired on constructors
            if (constructorInfo != null && isInjectionAnnotation(descriptor)) {
                constructorInfo.setAutowired(true);
            }
            return super.visitAnnotation(descriptor, visible);
        }

        @Override
        public void visitLineNumber(int line, Label start) {
            if (firstLineNumber < 0) {
                firstLineNumber = line;
            }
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
            // Set source location on node
            node.setSourceFile(sourceFile);
            if (firstLineNumber > 0) {
                node.setLineNumber(firstLineNumber);
            }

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
     * <p>Contains all extracted information: class name, method nodes, call edges,
     * class hierarchy data, and Spring DI metadata.</p>
     */
    public static class Result {

        private final String className;
        private final List<Node> nodes;
        private final List<Edge> edges;
        private final String superName;
        private final List<String> interfaces;
        private final String springComponentType;
        private final List<InjectedField> injectedFields;

        /**
         * Creates a new Result.
         *
         * @param className the fully qualified class name
         * @param nodes     the method nodes extracted from the class
         * @param edges     the call edges extracted from the class
         */
        public Result(String className, List<Node> nodes, List<Edge> edges) {
            this(className, nodes, edges, null, List.of(), null, List.of());
        }

        /**
         * Creates a new Result with class hierarchy and Spring DI data.
         *
         * @param className           the fully qualified class name
         * @param nodes               the method nodes extracted from the class
         * @param edges               the call edges extracted from the class
         * @param superName           the superclass name (canonical format)
         * @param interfaces          the implemented interface names (canonical format)
         * @param springComponentType the Spring component type (e.g., "SERVICE"), or null
         * @param injectedFields      the list of injected fields detected
         */
        public Result(String className, List<Node> nodes, List<Edge> edges,
                       String superName, List<String> interfaces,
                       String springComponentType, List<InjectedField> injectedFields) {
            this.className = className;
            this.nodes = Collections.unmodifiableList(new ArrayList<>(nodes));
            this.edges = Collections.unmodifiableList(new ArrayList<>(edges));
            this.superName = superName;
            this.interfaces = interfaces != null ? List.copyOf(interfaces) : List.of();
            this.springComponentType = springComponentType;
            this.injectedFields = injectedFields != null
                    ? Collections.unmodifiableList(new ArrayList<>(injectedFields))
                    : List.of();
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
         * Returns the superclass name in canonical format, or null.
         *
         * @return the superclass name (e.g., "java.lang.Object")
         */
        public String getSuperName() {
            return superName;
        }

        /**
         * Returns the implemented interface names in canonical format.
         *
         * @return unmodifiable list of interface names
         */
        public List<String> getInterfaces() {
            return interfaces;
        }

        /**
         * Returns the Spring component type if this class is annotated with a Spring stereotype.
         *
         * @return the component type (e.g., "SERVICE", "REPOSITORY"), or null if not a Spring component
         */
        public String getSpringComponentType() {
            return springComponentType;
        }

        /**
         * Returns the list of injected fields detected on this class.
         *
         * @return unmodifiable list of injected fields
         */
        public List<InjectedField> getInjectedFields() {
            return injectedFields;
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
                    ", springComponentType=" + springComponentType +
                    ", injectedFields=" + injectedFields.size() +
                    '}';
        }
    }

    /**
     * Represents a field detected as injected via Spring DI annotations.
     */
    public static class InjectedField {

        private final String fieldName;
        private final String typeName;
        private final String annotationType;

        /**
         * Creates a new InjectedField.
         *
         * @param fieldName      the field name
         * @param typeName       the canonical class name of the field type
         * @param annotationType the annotation type (e.g., "AUTOWIRED", "INJECT", "CONSTRUCTOR")
         */
        public InjectedField(String fieldName, String typeName, String annotationType) {
            this.fieldName = fieldName;
            this.typeName = typeName;
            this.annotationType = annotationType;
        }

        public String getFieldName() {
            return fieldName;
        }

        public String getTypeName() {
            return typeName;
        }

        public String getAnnotationType() {
            return annotationType;
        }

        @Override
        public String toString() {
            return "InjectedField{" +
                    "fieldName='" + fieldName + '\'' +
                    ", typeName='" + typeName + '\'' +
                    ", annotationType='" + annotationType + '\'' +
                    '}';
        }
    }

    /**
     * Tracks constructor information for constructor injection detection.
     */
    static class ConstructorInfo {

        private final String descriptor;
        private boolean autowired;

        ConstructorInfo(String descriptor) {
            this.descriptor = descriptor;
        }

        boolean isDefaultNoArg() {
            return "()V".equals(descriptor);
        }

        boolean isAutowired() {
            return autowired;
        }

        void setAutowired(boolean autowired) {
            this.autowired = autowired;
        }

        /**
         * Parses the constructor descriptor to extract parameter type names.
         * E.g., "(Lcom/example/OrderRepository;Lcom/example/PaymentService;)V"
         * becomes ["com.example.OrderRepository", "com.example.PaymentService"]
         */
        List<String> getParameterTypes() {
            Type[] argTypes = Type.getArgumentTypes(descriptor);
            List<String> result = new ArrayList<>();
            for (Type argType : argTypes) {
                if (argType.getSort() == Type.OBJECT) {
                    result.add(argType.getClassName());
                } else if (argType.getSort() == Type.ARRAY
                        && argType.getElementType().getSort() == Type.OBJECT) {
                    result.add(argType.getElementType().getClassName());
                }
                // Skip primitive types — they can't be injected
            }
            return result;
        }
    }
}
