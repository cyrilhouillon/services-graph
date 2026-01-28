package com.servicesgraph.core.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.fasterxml.jackson.annotation.JsonIgnore;

import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Represents a method node in the call graph.
 *
 * <p>Each node represents a single method in the analyzed codebase. Nodes are uniquely
 * identified by their fully qualified name including the method descriptor to handle
 * method overloading.</p>
 *
 * <h2>Node ID Format</h2>
 * <p>Node IDs follow the JVM internal format:</p>
 * <pre>{@code
 * fully.qualified.ClassName.methodName(parameterDescriptor)returnDescriptor
 * }</pre>
 *
 * <p>Examples:</p>
 * <ul>
 *   <li>{@code com.example.OrderService.process(Lcom/example/Order;)V} - void process(Order)</li>
 *   <li>{@code com.example.OrderService.<init>()V} - constructor with no args</li>
 * </ul>
 *
 * <h2>JSON Serialization</h2>
 * <p>Nodes serialize to Cytoscape.js format when wrapped in a data wrapper:</p>
 * <pre>{@code
 * {
 *   "data": {
 *     "id": "com.example.OrderService.process(Lcom/example/Order;)V",
 *     "label": "OrderService.process(Order)",
 *     "className": "com.example.OrderService",
 *     "methodName": "process",
 *     "methodDescriptor": "(Lcom/example/Order;)V",
 *     "type": "METHOD",
 *     "useCases": ["OrderCreation"]
 *   }
 * }
 * }</pre>
 *
 * @see NodeType
 * @see Graph
 */
@JsonPropertyOrder({"id", "label", "className", "methodName", "methodDescriptor", "type", "useCases", "sourceLocation", "entryPoint", "entryPointType", "outputPoint", "outputPointType"})
@JsonInclude(JsonInclude.Include.NON_NULL)
public class Node {

    private final String id;
    private final String label;
    private final String className;
    private final String methodName;
    private final String methodDescriptor;
    private NodeType type;
    private final Set<String> useCases;
    private String sourceFile;
    private Integer lineNumber;
    private boolean entryPoint;
    private String entryPointType;
    private boolean outputPoint;
    private String outputPointType;

    /**
     * Creates a new Node with the specified properties.
     *
     * @param id               the unique identifier (className + methodName + methodDescriptor)
     * @param label            human-readable label for UI display
     * @param className        the fully qualified class name
     * @param methodName       the method name
     * @param methodDescriptor the JVM method descriptor (e.g., "(Ljava/lang/String;)V")
     * @param type             the node type (METHOD, ENTRY_POINT, or OUTPUT_POINT)
     */
    public Node(String id, String label, String className, String methodName,
                String methodDescriptor, NodeType type) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.label = Objects.requireNonNull(label, "label must not be null");
        this.className = Objects.requireNonNull(className, "className must not be null");
        this.methodName = Objects.requireNonNull(methodName, "methodName must not be null");
        this.methodDescriptor = Objects.requireNonNull(methodDescriptor, "methodDescriptor must not be null");
        this.type = type != null ? type : NodeType.METHOD;
        this.useCases = new HashSet<>();
    }

    /**
     * Jackson deserialization constructor.
     *
     * @param id               the unique identifier
     * @param label            human-readable label
     * @param className        the fully qualified class name
     * @param methodName       the method name
     * @param methodDescriptor the JVM method descriptor
     * @param type             the node type
     * @param useCases         the set of use case names
     * @param sourceFile       the source file name (optional, legacy format)
     * @param lineNumber       the line number (optional, legacy format)
     * @param sourceLocation   the composite source location map with "file" and "line" keys (optional, preferred format)
     * @param entryPoint       whether this node is an entry point (optional)
     * @param entryPointType   the type of entry point detection (optional)
     * @param outputPoint      whether this node is an output point (optional)
     * @param outputPointType  the type of output point detection (optional)
     */
    @JsonCreator
    public Node(
            @JsonProperty("id") String id,
            @JsonProperty("label") String label,
            @JsonProperty("className") String className,
            @JsonProperty("methodName") String methodName,
            @JsonProperty("methodDescriptor") String methodDescriptor,
            @JsonProperty("type") NodeType type,
            @JsonProperty("useCases") Set<String> useCases,
            @JsonProperty("sourceFile") String sourceFile,
            @JsonProperty("lineNumber") Integer lineNumber,
            @JsonProperty("sourceLocation") Map<String, Object> sourceLocation,
            @JsonProperty("entryPoint") Boolean entryPoint,
            @JsonProperty("entryPointType") String entryPointType,
            @JsonProperty("outputPoint") Boolean outputPoint,
            @JsonProperty("outputPointType") String outputPointType) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.label = Objects.requireNonNull(label, "label must not be null");
        this.className = Objects.requireNonNull(className, "className must not be null");
        this.methodName = Objects.requireNonNull(methodName, "methodName must not be null");
        this.methodDescriptor = Objects.requireNonNull(methodDescriptor, "methodDescriptor must not be null");
        this.type = type != null ? type : NodeType.METHOD;
        this.useCases = useCases != null ? new HashSet<>(useCases) : new HashSet<>();
        // Support both legacy separate fields and new sourceLocation object
        if (sourceLocation != null) {
            Object file = sourceLocation.get("file");
            Object line = sourceLocation.get("line");
            this.sourceFile = file instanceof String s ? s : sourceFile;
            this.lineNumber = line instanceof Number n ? n.intValue() : lineNumber;
        } else {
            this.sourceFile = sourceFile;
            this.lineNumber = lineNumber;
        }
        this.entryPoint = entryPoint != null && entryPoint;
        this.entryPointType = entryPointType;
        this.outputPoint = outputPoint != null && outputPoint;
        this.outputPointType = outputPointType;
    }

    /**
     * Creates a unique node ID from class name, method name, and method descriptor.
     *
     * @param className        the fully qualified class name
     * @param methodName       the method name
     * @param methodDescriptor the JVM method descriptor
     * @return the unique node ID
     */
    public static String createId(String className, String methodName, String methodDescriptor) {
        Objects.requireNonNull(className, "className must not be null");
        Objects.requireNonNull(methodName, "methodName must not be null");
        Objects.requireNonNull(methodDescriptor, "methodDescriptor must not be null");
        return className + "." + methodName + methodDescriptor;
    }

    /**
     * Creates a human-readable label from the method signature.
     *
     * <p>Converts JVM descriptor format to human-readable format:</p>
     * <ul>
     *   <li>{@code (Lcom/example/Order;)V} becomes {@code (Order)}</li>
     *   <li>{@code (Ljava/lang/String;I)V} becomes {@code (String, int)}</li>
     * </ul>
     *
     * @param className        the fully qualified class name
     * @param methodName       the method name
     * @param methodDescriptor the JVM method descriptor
     * @return a human-readable label like "OrderService.process(Order)"
     */
    public static String createHumanReadableLabel(String className, String methodName, String methodDescriptor) {
        String simpleClassName = className.contains(".")
                ? className.substring(className.lastIndexOf('.') + 1)
                : className;

        String params = parseDescriptorToHumanReadable(methodDescriptor);
        return simpleClassName + "." + methodName + "(" + params + ")";
    }

    /**
     * Parses a JVM method descriptor to extract human-readable parameter types.
     *
     * @param descriptor the JVM method descriptor (e.g., "(Ljava/lang/String;I)V")
     * @return comma-separated parameter types (e.g., "String, int")
     */
    private static String parseDescriptorToHumanReadable(String descriptor) {
        if (descriptor == null || !descriptor.startsWith("(")) {
            return "";
        }

        int endParams = descriptor.indexOf(')');
        if (endParams <= 1) {
            return "";
        }

        String params = descriptor.substring(1, endParams);
        StringBuilder result = new StringBuilder();
        int i = 0;

        while (i < params.length()) {
            if (result.length() > 0) {
                result.append(", ");
            }

            char c = params.charAt(i);
            switch (c) {
                case 'B' -> { result.append("byte"); i++; }
                case 'C' -> { result.append("char"); i++; }
                case 'D' -> { result.append("double"); i++; }
                case 'F' -> { result.append("float"); i++; }
                case 'I' -> { result.append("int"); i++; }
                case 'J' -> { result.append("long"); i++; }
                case 'S' -> { result.append("short"); i++; }
                case 'Z' -> { result.append("boolean"); i++; }
                case 'V' -> { result.append("void"); i++; }
                case 'L' -> {
                    int semicolon = params.indexOf(';', i);
                    if (semicolon > i) {
                        String fullType = params.substring(i + 1, semicolon).replace('/', '.');
                        String simpleType = fullType.contains(".")
                                ? fullType.substring(fullType.lastIndexOf('.') + 1)
                                : fullType;
                        result.append(simpleType);
                        i = semicolon + 1;
                    } else {
                        i++;
                    }
                }
                case '[' -> {
                    // Count array dimensions
                    int dims = 0;
                    while (i < params.length() && params.charAt(i) == '[') {
                        dims++;
                        i++;
                    }
                    // Get the base type
                    if (i < params.length()) {
                        char baseType = params.charAt(i);
                        String typeName;
                        if (baseType == 'L') {
                            int semi = params.indexOf(';', i);
                            if (semi > i) {
                                String fullType = params.substring(i + 1, semi).replace('/', '.');
                                typeName = fullType.contains(".")
                                        ? fullType.substring(fullType.lastIndexOf('.') + 1)
                                        : fullType;
                                i = semi + 1;
                            } else {
                                typeName = "Object";
                                i++;
                            }
                        } else {
                            typeName = switch (baseType) {
                                case 'B' -> "byte";
                                case 'C' -> "char";
                                case 'D' -> "double";
                                case 'F' -> "float";
                                case 'I' -> "int";
                                case 'J' -> "long";
                                case 'S' -> "short";
                                case 'Z' -> "boolean";
                                default -> "Object";
                            };
                            i++;
                        }
                        result.append(typeName);
                        result.append("[]".repeat(dims));
                    }
                }
                default -> i++;
            }
        }

        return result.toString();
    }

    /**
     * Returns a human-readable label for this node.
     *
     * @return the human-readable label
     */
    public String toHumanReadableLabel() {
        return createHumanReadableLabel(className, methodName, methodDescriptor);
    }

    // Getters

    @JsonProperty("id")
    public String getId() {
        return id;
    }

    @JsonProperty("label")
    public String getLabel() {
        return label;
    }

    @JsonProperty("className")
    public String getClassName() {
        return className;
    }

    @JsonProperty("methodName")
    public String getMethodName() {
        return methodName;
    }

    @JsonProperty("methodDescriptor")
    public String getMethodDescriptor() {
        return methodDescriptor;
    }

    @JsonProperty("type")
    public NodeType getType() {
        return type;
    }

    public void setType(NodeType type) {
        this.type = type != null ? type : NodeType.METHOD;
    }

    @JsonProperty("useCases")
    @JsonInclude(JsonInclude.Include.NON_EMPTY)
    public Set<String> getUseCases() {
        return Collections.unmodifiableSet(useCases);
    }

    /**
     * Adds a use case to this node.
     *
     * @param useCase the use case name to add
     */
    public void addUseCase(String useCase) {
        if (useCase != null) {
            this.useCases.add(useCase);
        }
    }

    /**
     * Checks if this node belongs to the specified use case.
     *
     * @param useCase the use case name
     * @return true if this node belongs to the use case
     */
    public boolean hasUseCase(String useCase) {
        return useCases.contains(useCase);
    }

    @JsonIgnore
    public String getSourceFile() {
        return sourceFile;
    }

    public void setSourceFile(String sourceFile) {
        this.sourceFile = sourceFile;
    }

    @JsonIgnore
    public Integer getLineNumber() {
        return lineNumber;
    }

    public void setLineNumber(Integer lineNumber) {
        this.lineNumber = lineNumber;
    }

    /**
     * Returns the source location as a composite object for frontend compatibility.
     * The frontend expects {@code sourceLocation: { file: string, line: number }}.
     *
     * @return a map with "file" and "line" keys, or null if source info is incomplete
     */
    @JsonProperty("sourceLocation")
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public Map<String, Object> getSourceLocation() {
        if (sourceFile == null || lineNumber == null) {
            return null;
        }
        return Map.of("file", sourceFile, "line", lineNumber);
    }

    /**
     * Sets source location from a deserialized JSON object.
     *
     * @param sourceLocation map with "file" and "line" keys
     */
    @JsonProperty("sourceLocation")
    public void setSourceLocation(Map<String, Object> sourceLocation) {
        if (sourceLocation != null) {
            Object file = sourceLocation.get("file");
            Object line = sourceLocation.get("line");
            if (file instanceof String s) {
                this.sourceFile = s;
            }
            if (line instanceof Number n) {
                this.lineNumber = n.intValue();
            }
        }
    }

    /**
     * Returns whether this node is an entry point.
     * Entry points are methods with no callers in the analyzed project.
     *
     * @return true if this node is an entry point
     */
    @JsonProperty("entryPoint")
    @JsonInclude(JsonInclude.Include.NON_DEFAULT)
    public boolean isEntryPoint() {
        return entryPoint;
    }

    /**
     * Sets whether this node is an entry point.
     *
     * @param entryPoint true if this node should be marked as an entry point
     */
    public void setEntryPoint(boolean entryPoint) {
        this.entryPoint = entryPoint;
    }

    /**
     * Returns the type of entry point detection that identified this node.
     * Common values include "NO_CALLERS", "REST_CONTROLLER", "ANNOTATED".
     *
     * @return the entry point type, or null if not an entry point
     */
    @JsonProperty("entryPointType")
    @JsonInclude(JsonInclude.Include.NON_EMPTY)
    public String getEntryPointType() {
        return entryPointType;
    }

    /**
     * Sets the entry point type.
     *
     * @param entryPointType the type of entry point detection
     */
    public void setEntryPointType(String entryPointType) {
        this.entryPointType = entryPointType;
    }

    /**
     * Returns whether this node is an output point.
     * Output points are methods with no implementation in the analyzed project
     * (external library calls).
     *
     * @return true if this node is an output point
     */
    @JsonProperty("outputPoint")
    @JsonInclude(JsonInclude.Include.NON_DEFAULT)
    public boolean isOutputPoint() {
        return outputPoint;
    }

    /**
     * Sets whether this node is an output point.
     *
     * @param outputPoint true if this node should be marked as an output point
     */
    public void setOutputPoint(boolean outputPoint) {
        this.outputPoint = outputPoint;
    }

    /**
     * Returns the type of output point detection that identified this node.
     * Common values include "EXTERNAL_CALL".
     *
     * @return the output point type, or null if not an output point
     */
    @JsonProperty("outputPointType")
    @JsonInclude(JsonInclude.Include.NON_EMPTY)
    public String getOutputPointType() {
        return outputPointType;
    }

    /**
     * Sets the output point type.
     *
     * @param outputPointType the type of output point detection
     */
    public void setOutputPointType(String outputPointType) {
        this.outputPointType = outputPointType;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Node node = (Node) o;
        return Objects.equals(id, node.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "Node{" +
                "id='" + id + '\'' +
                ", type=" + type +
                ", useCases=" + useCases +
                '}';
    }

    /**
     * Builder for creating Node instances.
     */
    public static class Builder {
        private String className;
        private String methodName;
        private String methodDescriptor;
        private NodeType type = NodeType.METHOD;
        private String sourceFile;
        private Integer lineNumber;
        private boolean entryPoint;
        private String entryPointType;
        private boolean outputPoint;
        private String outputPointType;
        private final Set<String> useCases = new HashSet<>();

        public Builder className(String className) {
            this.className = className;
            return this;
        }

        public Builder methodName(String methodName) {
            this.methodName = methodName;
            return this;
        }

        public Builder methodDescriptor(String methodDescriptor) {
            this.methodDescriptor = methodDescriptor;
            return this;
        }

        public Builder type(NodeType type) {
            this.type = type;
            return this;
        }

        public Builder sourceFile(String sourceFile) {
            this.sourceFile = sourceFile;
            return this;
        }

        public Builder lineNumber(Integer lineNumber) {
            this.lineNumber = lineNumber;
            return this;
        }

        public Builder entryPoint(boolean entryPoint) {
            this.entryPoint = entryPoint;
            return this;
        }

        public Builder entryPointType(String entryPointType) {
            this.entryPointType = entryPointType;
            return this;
        }

        public Builder outputPoint(boolean outputPoint) {
            this.outputPoint = outputPoint;
            return this;
        }

        public Builder outputPointType(String outputPointType) {
            this.outputPointType = outputPointType;
            return this;
        }

        public Builder addUseCase(String useCase) {
            if (useCase != null) {
                this.useCases.add(useCase);
            }
            return this;
        }

        public Node build() {
            String id = Node.createId(className, methodName, methodDescriptor);
            String label = Node.createHumanReadableLabel(className, methodName, methodDescriptor);
            Node node = new Node(id, label, className, methodName, methodDescriptor, type);
            node.setSourceFile(sourceFile);
            node.setLineNumber(lineNumber);
            node.setEntryPoint(entryPoint);
            node.setEntryPointType(entryPointType);
            node.setOutputPoint(outputPoint);
            node.setOutputPointType(outputPointType);
            useCases.forEach(node::addUseCase);
            return node;
        }
    }

    public static Builder builder() {
        return new Builder();
    }
}
