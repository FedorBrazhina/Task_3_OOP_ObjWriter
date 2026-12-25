package com.cgvsu.objwriter;

import com.cgvsu.math.Vector2f;
import com.cgvsu.math.Vector3f;
import com.cgvsu.model.Model;
import com.cgvsu.model.Polygon;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class ObjWriter {

    private static final String OBJ_VERTEX_TOKEN = "v";
    private static final String OBJ_TEXTURE_TOKEN = "vt";
    private static final String OBJ_NORMAL_TOKEN = "vn";
    private static final String OBJ_FACE_TOKEN = "f";
    private static final String LINE_SEPARATOR = "\n";

    private ObjWriter() {
    }

    public static void writeToFile(Model model, Path path) {
        if (path == null) {
            throw new com.cgvsu.objwriter.ObjWriterException("File path is null.");
        }

        final String content = write(model);

        try {
            Files.writeString(path, content, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new com.cgvsu.objwriter.ObjWriterException("Failed to write file: " + path, e);
        }
    }

    public static String write(Model model) {
        if (model == null) {
            throw new com.cgvsu.objwriter.ObjWriterException("Model is null.");
        }
        validateModel(model);

        final StringBuilder result = new StringBuilder();

        for (Vector3f vertex : model.vertices) {
            result.append(vertexToString(vertex)).append(LINE_SEPARATOR);
        }
        for (Vector2f textureVertex : model.textureVertices) {
            result.append(textureVertexToString(textureVertex)).append(LINE_SEPARATOR);
        }
        for (Vector3f normal : model.normals) {
            result.append(normalToString(normal)).append(LINE_SEPARATOR);
        }
        for (Polygon polygon : model.polygons) {
            result.append(faceToString(polygon)).append(LINE_SEPARATOR);
        }

        return result.toString();
    }

    protected static String vertexToString(Vector3f vertex) {
        if (vertex == null) {
            throw new com.cgvsu.objwriter.ObjWriterException("Vertex is null.");
        }
        return OBJ_VERTEX_TOKEN + " "
                + formatFloat(vertex.getX()) + " "
                + formatFloat(vertex.getY()) + " "
                + formatFloat(vertex.getZ());
    }

    protected static String textureVertexToString(Vector2f textureVertex) {
        if (textureVertex == null) {
            throw new com.cgvsu.objwriter.ObjWriterException("Texture vertex is null.");
        }
        return OBJ_TEXTURE_TOKEN + " "
                + formatFloat(textureVertex.getX()) + " "
                + formatFloat(textureVertex.getY());
    }

    protected static String normalToString(Vector3f normal) {
        if (normal == null) {
            throw new com.cgvsu.objwriter.ObjWriterException("Normal is null.");
        }
        return OBJ_NORMAL_TOKEN + " "
                + formatFloat(normal.getX()) + " "
                + formatFloat(normal.getY()) + " "
                + formatFloat(normal.getZ());
    }

    protected static String faceToString(Polygon polygon) {
        if (polygon == null) {
            throw new com.cgvsu.objwriter.ObjWriterException("Polygon is null.");
        }

        final List<Integer> vertexIndices = polygon.getVertexIndices();
        final List<Integer> textureIndices = polygon.getTextureVertexIndices();
        final List<Integer> normalIndices = polygon.getNormalIndices();

        if (vertexIndices.size() < 3) {
            throw new com.cgvsu.objwriter.ObjWriterException("Polygon must have at least 3 vertices.");
        }

        final boolean hasTexture = !textureIndices.isEmpty();
        final boolean hasNormals = !normalIndices.isEmpty();

        if (hasTexture && textureIndices.size() != vertexIndices.size()) {
            throw new com.cgvsu.objwriter.ObjWriterException("Polygon texture indices count differs from vertex indices count.");
        }
        if (hasNormals && normalIndices.size() != vertexIndices.size()) {
            throw new com.cgvsu.objwriter.ObjWriterException("Polygon normal indices count differs from vertex indices count.");
        }

        final StringBuilder result = new StringBuilder(OBJ_FACE_TOKEN);
        for (int i = 0; i < vertexIndices.size(); i++) {
            result.append(' ').append(vertexIndices.get(i) + 1);

            if (hasTexture || hasNormals) {
                result.append('/');
                if (hasTexture) {
                    result.append(textureIndices.get(i) + 1);
                }
                if (hasNormals) {
                    result.append('/').append(normalIndices.get(i) + 1);
                }
            }
        }
        return result.toString();
    }

    private static void validateModel(Model model) {
        int polygonNumber = 0;
        for (Polygon polygon : model.polygons) {
            polygonNumber++;
            if (polygon == null) {
                throw new com.cgvsu.objwriter.ObjWriterException("Polygon " + polygonNumber + " is null.");
            }
            validateIndices(polygon.getVertexIndices(), model.vertices.size(), "vertex", polygonNumber);
            validateIndices(polygon.getTextureVertexIndices(), model.textureVertices.size(), "texture vertex", polygonNumber);
            validateIndices(polygon.getNormalIndices(), model.normals.size(), "normal", polygonNumber);
        }
    }

    private static void validateIndices(List<Integer> indices, int limit, String name, int polygonNumber) {
        for (Integer index : indices) {
            if (index == null || index < 0 || index >= limit) {
                throw new com.cgvsu.objwriter.ObjWriterException(
                        "Polygon " + polygonNumber + ": " + name + " index " + index + " is out of range.");
            }
        }
    }

    private static String formatFloat(float value) {
        if (!Float.isFinite(value)) {
            throw new com.cgvsu.objwriter.ObjWriterException("Coordinate is not a finite number: " + value);
        }
        return new BigDecimal(Float.toString(value)).toPlainString();
    }
}