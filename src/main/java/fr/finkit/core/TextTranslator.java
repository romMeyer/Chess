package fr.finkit.core;

import ai.djl.ndarray.NDList;
import ai.djl.translate.*;
import ai.djl.ndarray.NDArray;
import ai.djl.ndarray.NDManager;

public class TextTranslator implements Translator<String, String> {

    @Override
    public NDList processInput(TranslatorContext ctx, String input) {
        NDManager manager = ctx.getNDManager();
        // TODO: convertir le prompt en tokens, puis NDArray
        // Exemple simplifié : encode chaque caractère en int
        int[] tokens = input.chars().toArray();
        NDArray array = manager.create(tokens);
        return new NDList(array);
    }

    @Override
    public String processOutput(TranslatorContext ctx, NDList list) {
        NDArray array = list.getFirst();
        int[] tokens = array.toIntArray();
        // TODO: convertir tokens en String
        StringBuilder sb = new StringBuilder();
        for (int t : tokens) {
            sb.append((char) t);
        }
        return sb.toString();
    }

    @Override
    public Batchifier getBatchifier() {
        return null;
    }
}