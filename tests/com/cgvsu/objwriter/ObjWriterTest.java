package com.cgvsu.objwriter;

import com.cgvsu.math.Vector2f;
import com.cgvsu.math.Vector3f;
import com.cgvsu.model.Model;
import com.cgvsu.model.Polygon;
import com.cgvsu.objreader.ObjReader;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;

class ObjWriterTest {

    private static ArrayList<Integer> list(int... values) {
        ArrayList<Integer> result = new ArrayList<>();
        for (int value : values) {
            result.add(value);
        }
        return result;
    }

    private static Polygon polygon(ArrayList<Integer> v, ArrayList<Integer> t, ArrayList<Integer> n) {
        Polygon polygon = new Polygon();
        polygon.setVertexIndices(v);
        if (t != null) {
            polygon.setTextureVertexIndices(t);
        }
        if (n != null) {
            polygon.setNormalIndices(n);
        }
        return polygon;
    }

    private static Model triangleModel() {
        Model model = new Model();
        model.vertices.add(new Vector3f(0, 0, 0));
        model.vertices.add(new Vector3f(1, 0, 0));
        model.vertices.add(new Vector3f(0, 1, 0));
        model.textureVertices.add(new Vector2f(0, 0));
        model.textureVertices.add(new Vector2f(1, 0));
        model.textureVertices.add(new Vector2f(0, 1));
        model.normals.add(new Vector3f(0, 0, 1));
        model.polygons.add(polygon(list(0, 1, 2), list(0, 1, 2), list(0, 0, 0)));
        return model;
    }

    //вершины, текстуры, нормали

    @Test
    public void testVertexToString() {
        Assertions.assertEquals("v 1.5 2.0 -3.25", ObjWriter.vertexToString(new Vector3f(1.5f, 2f, -3.25f)));
    }

    @Test
    public void testVertexToStringNoScientificNotation() {
        String result = ObjWriter.vertexToString(new Vector3f(1e-5f, 1e10f, 0f));
        Assertions.assertFalse(result.contains("E"));
        Assertions.assertEquals(1e-5f, Float.parseFloat(result.split(" ")[1]));
    }

    @Test
    public void testVertexToStringNaN() {
        Assertions.assertThrows(ObjWriterException.class,
                () -> ObjWriter.vertexToString(new Vector3f(Float.NaN, 0, 0)));
    }

    @Test
    public void testVertexToStringInfinity() {
        Assertions.assertThrows(ObjWriterException.class,
                () -> ObjWriter.vertexToString(new Vector3f(0, Float.POSITIVE_INFINITY, 0)));
    }

    @Test
    public void testVertexToStringNull() {
        Assertions.assertThrows(ObjWriterException.class, () -> ObjWriter.vertexToString(null));
    }

    @Test
    public void testTextureVertexToString() {
        Assertions.assertEquals("vt 0.3 0.7", ObjWriter.textureVertexToString(new Vector2f(0.3f, 0.7f)));
    }

    @Test
    public void testNormalToString() {
        Assertions.assertEquals("vn 0.0 0.0 1.0", ObjWriter.normalToString(new Vector3f(0, 0, 1)));
    }

    //полигоны

    @Test
    public void testFaceVerticesOnly() {
        Assertions.assertEquals("f 1 2 3",
                ObjWriter.faceToString(polygon(list(0, 1, 2), null, null)));
    }

    @Test
    public void testFaceWithTexture() {
        Assertions.assertEquals("f 1/4 2/5 3/6",
                ObjWriter.faceToString(polygon(list(0, 1, 2), list(3, 4, 5), null)));
    }

    @Test
    public void testFaceWithNormalsOnly() {
        Assertions.assertEquals("f 1//1 2//1 3//1",
                ObjWriter.faceToString(polygon(list(0, 1, 2), null, list(0, 0, 0))));
    }

    @Test
    public void testFaceWithTextureAndNormals() {
        Assertions.assertEquals("f 1/1/1 2/2/1 3/3/1",
                ObjWriter.faceToString(polygon(list(0, 1, 2), list(0, 1, 2), list(0, 0, 0))));
    }

    @Test
    public void testFaceQuad() {
        Assertions.assertEquals("f 1 2 3 4",
                ObjWriter.faceToString(polygon(list(0, 1, 2, 3), null, null)));
    }

    @Test
    public void testFaceTooFewVertices() {
        Assertions.assertThrows(ObjWriterException.class, () -> ObjWriter.faceToString(new Polygon()));
    }

    @Test
    public void testFaceTextureCountMismatch() {
        Polygon polygon = polygon(list(0, 1, 2, 3), list(0, 1, 2), null);
        Assertions.assertThrows(ObjWriterException.class, () -> ObjWriter.faceToString(polygon));
    }

    @Test
    public void testFaceNormalCountMismatch() {
        Polygon polygon = polygon(list(0, 1, 2, 3), null, list(0, 1, 2));
        Assertions.assertThrows(ObjWriterException.class, () -> ObjWriter.faceToString(polygon));
    }

    @Test
    public void testFaceNull() {
        Assertions.assertThrows(ObjWriterException.class, () -> ObjWriter.faceToString(null));
    }

    //модель целиком

    @Test
    public void testWriteEmptyModel() {
        Assertions.assertEquals("", ObjWriter.write(new Model()));
    }

    @Test
    public void testWriteNullModel() {
        Assertions.assertThrows(ObjWriterException.class, () -> ObjWriter.write(null));
    }

    @Test
    public void testWriteTriangleModel() {
        String expected = "v 0.0 0.0 0.0\n"
                + "v 1.0 0.0 0.0\n"
                + "v 0.0 1.0 0.0\n"
                + "vt 0.0 0.0\n"
                + "vt 1.0 0.0\n"
                + "vt 0.0 1.0\n"
                + "vn 0.0 0.0 1.0\n"
                + "f 1/1/1 2/2/1 3/3/1\n";
        Assertions.assertEquals(expected, ObjWriter.write(triangleModel()));
    }

    @Test
    public void testWriteVertexIndexOutOfRange() {
        Model model = triangleModel();
        model.polygons.add(polygon(list(0, 1, 5), null, null));
        ObjWriterException exception = Assertions.assertThrows(ObjWriterException.class, () -> ObjWriter.write(model));
        Assertions.assertTrue(exception.getMessage().contains("Polygon 2"));
    }

    @Test
    public void testWriteNegativeIndex() {
        Model model = triangleModel();
        model.polygons.add(polygon(list(0, -1, 2), null, null));
        Assertions.assertThrows(ObjWriterException.class, () -> ObjWriter.write(model));
    }

    @Test
    public void testWriteTextureIndexOutOfRange() {
        Model model = triangleModel();
        model.polygons.add(polygon(list(0, 1, 2), list(0, 1, 9), null));
        Assertions.assertThrows(ObjWriterException.class, () -> ObjWriter.write(model));
    }

    @Test
    public void testWriteNormalIndexOutOfRange() {
        Model model = triangleModel();
        model.polygons.add(polygon(list(0, 1, 2), null, list(0, 0, 1)));
        Assertions.assertThrows(ObjWriterException.class, () -> ObjWriter.write(model));
    }

    //круговая проверка с ObjReader

    @Test
    public void testRoundTripModel() {
        Model original = triangleModel();
        Model restored = ObjReader.read(ObjWriter.write(original));

        Assertions.assertEquals(original.vertices.size(), restored.vertices.size());
        for (int i = 0; i < original.vertices.size(); i++) {
            Assertions.assertTrue(original.vertices.get(i).equals(restored.vertices.get(i)));
        }
        Assertions.assertEquals(original.textureVertices.size(), restored.textureVertices.size());
        Assertions.assertEquals(original.normals.size(), restored.normals.size());
        Assertions.assertEquals(1, restored.polygons.size());

        Polygon a = original.polygons.get(0);
        Polygon b = restored.polygons.get(0);
        Assertions.assertEquals(a.getVertexIndices(), b.getVertexIndices());
        Assertions.assertEquals(a.getTextureVertexIndices(), b.getTextureVertexIndices());
        Assertions.assertEquals(a.getNormalIndices(), b.getNormalIndices());
    }

    @Test
    public void testRoundTripTextIsStable() {
        String first = ObjWriter.write(triangleModel());
        String second = ObjWriter.write(ObjReader.read(first));
        Assertions.assertEquals(first, second);
    }

    @Test
    public void testRoundTripWithoutTexturesAndNormals() {
        Model model = new Model();
        model.vertices.add(new Vector3f(0, 0, 0));
        model.vertices.add(new Vector3f(1, 0, 0));
        model.vertices.add(new Vector3f(0, 1, 0));
        model.polygons.add(polygon(list(0, 1, 2), null, null));

        Model restored = ObjReader.read(ObjWriter.write(model));
        Assertions.assertEquals(1, restored.polygons.size());
        Assertions.assertTrue(restored.polygons.get(0).getTextureVertexIndices().isEmpty());
        Assertions.assertTrue(restored.polygons.get(0).getNormalIndices().isEmpty());
    }

    //запись в файл

    @Test
    public void testWriteToFile(@TempDir Path tempDir) throws IOException {
        Path file = tempDir.resolve("model.obj");
        ObjWriter.writeToFile(triangleModel(), file);

        String content = Files.readString(file, StandardCharsets.UTF_8);
        Assertions.assertEquals(ObjWriter.write(triangleModel()), content);
    }

    @Test
    public void testWriteToFileCyrillicPathWithSpaces(@TempDir Path tempDir) throws IOException {
        Path folder = Files.createDirectory(tempDir.resolve("папка с пробелом"));
        Path file = folder.resolve("модель 1.obj");
        ObjWriter.writeToFile(triangleModel(), file);

        Assertions.assertTrue(Files.exists(file));
        Assertions.assertEquals(ObjWriter.write(triangleModel()), Files.readString(file, StandardCharsets.UTF_8));
    }

    @Test
    public void testWriteToFileOverwritesExisting(@TempDir Path tempDir) throws IOException {
        Path file = tempDir.resolve("model.obj");
        Files.writeString(file, "старое содержимое");
        ObjWriter.writeToFile(new Model(), file);
        Assertions.assertEquals("", Files.readString(file));
    }

    @Test
    public void testWriteToFileNullPath() {
        Assertions.assertThrows(ObjWriterException.class, () -> ObjWriter.writeToFile(new Model(), null));
    }

    @Test
    public void testWriteToFileMissingDirectory(@TempDir Path tempDir) {
        Path file = tempDir.resolve("нет такой папки").resolve("model.obj");
        Assertions.assertThrows(ObjWriterException.class, () -> ObjWriter.writeToFile(new Model(), file));
    }

    @Test
    public void testInvalidModelDoesNotCreateFile(@TempDir Path tempDir) {
        Model model = triangleModel();
        model.polygons.add(polygon(list(0, 1, 7), null, null));
        Path file = tempDir.resolve("broken.obj");

        Assertions.assertThrows(ObjWriterException.class, () -> ObjWriter.writeToFile(model, file));
        Assertions.assertFalse(Files.exists(file));
    }
}