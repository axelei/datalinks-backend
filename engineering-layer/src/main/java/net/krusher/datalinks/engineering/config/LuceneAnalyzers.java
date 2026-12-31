package net.krusher.datalinks.engineering.config;

import org.apache.lucene.analysis.Analyzer;
import org.apache.lucene.analysis.custom.CustomAnalyzer;

import java.io.IOException;

public final class LuceneAnalyzers {

    private LuceneAnalyzers() {
    }

    public static Analyzer edgeNGramAnalyzer() {
        try {
            return CustomAnalyzer.builder()
                    // Splits on punctuation too, so "¿Qué" is indexed as the word alone
                    .withTokenizer("standard")
                    .addTokenFilter("lowercase")
                    .addTokenFilter("stop")
                    // "aqui" and "aquí" find each other
                    .addTokenFilter("asciiFolding")
                    .addTokenFilter("edgeNGram", "minGramSize", "3", "maxGramSize", "15")
                    .build();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to build Lucene edge n-gram analyzer", e);
        }
    }
}
