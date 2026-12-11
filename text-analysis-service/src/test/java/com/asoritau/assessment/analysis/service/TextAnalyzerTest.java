package com.asoritau.assessment.analysis.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.asoritau.assessment.analysis.model.AnalysisResult;
import com.asoritau.assessment.analysis.model.WordFrequency;

class TextAnalyzerTest {

    private final TextAnalyzer analyzer = new TextAnalyzer();

    @Nested
    class Counts {

        @Test
        void countsWordsSeparatedByWhitespaceAndPunctuation() {
            assertThat(analyzer.analyze("The cat sat. The dog sat, too!").wordCount()).isEqualTo(7);
        }

        @Test
        void treatsApostropheAndHyphenAsPartOfOneWord() {
            AnalysisResult result = analyzer.analyze("It's a well-known fact");

            assertThat(result.wordCount()).isEqualTo(4);
            assertThat(result.topWords()).extracting(WordFrequency::word).contains("it's", "well-known");
        }

        @Test
        void countsWordsWithAccentedAndNonLatinLetters() {
            assertThat(analyzer.analyze("Café naïve Привет 你好").wordCount()).isEqualTo(4);
        }

        @Test
        void punctuationAndWhitespaceAreNotWords() {
            assertThat(analyzer.analyze("  ... !? ;  \n\t ").wordCount()).isZero();
        }

        @Test
        void charactersCountCodePointsIncludingSpacesAndPunctuation() {
            assertThat(analyzer.analyze("a b.").characterCount()).isEqualTo(4);
        }

        @Test
        void charactersCountASupplementaryCodePointOnce() {
            AnalysisResult result = analyzer.analyze("😀");

            assertThat(result.characterCount()).isEqualTo(1);
            assertThat(result.byteCount()).isEqualTo(4);
        }

        @Test
        void bytesAreTheUtf8LengthNotTheCharacterCount() {
            AnalysisResult result = analyzer.analyze("héllo");

            assertThat(result.characterCount()).isEqualTo(5);
            assertThat(result.byteCount()).isEqualTo(6);
        }

        @Test
        void emptyTextProducesEmptyResult() {
            AnalysisResult result = analyzer.analyze("");

            assertThat(result.wordCount()).isZero();
            assertThat(result.characterCount()).isZero();
            assertThat(result.byteCount()).isZero();
            assertThat(result.topWords()).isEmpty();
            assertThat(result.sentences()).isEmpty();
        }
    }

    @Nested
    class TopWords {

        @Test
        void ordersByFrequencyDescending() {
            List<WordFrequency> top = analyzer.analyze("b a a c c c").topWords();

            assertThat(top).containsExactly(
                    new WordFrequency("c", 3),
                    new WordFrequency("a", 2),
                    new WordFrequency("b", 1));
        }

        @Test
        void breaksTiesAlphabeticallySoResultsAreDeterministic() {
            List<WordFrequency> top = analyzer.analyze("pear apple mango").topWords();

            assertThat(top).extracting(WordFrequency::word).containsExactly("apple", "mango", "pear");
        }

        @Test
        void isCaseInsensitiveAndReportsLowercaseWords() {
            List<WordFrequency> top = analyzer.analyze("Hello hello HELLO").topWords();

            assertThat(top).containsExactly(new WordFrequency("hello", 3));
        }

        @Test
        void returnsAtMostTenWords() {
            List<WordFrequency> top = analyzer.analyze("a b c d e f g h i j k l").topWords();

            assertThat(top).hasSize(10);
            assertThat(top).extracting(WordFrequency::word)
                    .containsExactly("a", "b", "c", "d", "e", "f", "g", "h", "i", "j");
        }

        @Test
        void aFrequentWordBeatsAlphabeticallyEarlierRareWordsForTheLastSlots() {
            List<WordFrequency> top = analyzer.analyze("a b c d e f g h i j z z z").topWords();

            assertThat(top).hasSize(10);
            assertThat(top.get(0)).isEqualTo(new WordFrequency("z", 3));
            assertThat(top).extracting(WordFrequency::word).doesNotContain("j");
        }

        @Test
        void returnsFewerThanTenWhenThereAreFewerDistinctWords() {
            assertThat(analyzer.analyze("one two one").topWords()).hasSize(2);
        }
    }

    @Nested
    class Sentences {

        @ParameterizedTest(name = "\"{0}\"")
        @MethodSource("com.asoritau.assessment.analysis.service.TextAnalyzerTest#sentenceCases")
        void splitsAtTerminatorsAndKeepsDecimalNumbersIntact(String text, List<String> expected) {
            assertThat(analyzer.analyze(text).sentences()).containsExactlyElementsOf(expected);
        }

        @Test
        void returnedSentencesDoNotIncludeTheirTerminator() {
            assertThat(analyzer.analyze("Hello. Is it? Yes!").sentences())
                    .noneMatch(sentence -> sentence.matches(".*[.!?;]$"));
        }
    }

    static Stream<Arguments> sentenceCases() {
        return Stream.of(
                Arguments.of("One. Two. Three.", List.of("One", "Two", "Three")),
                Arguments.of("No terminator at all", List.of("No terminator at all")),
                Arguments.of("Really? Yes! Maybe; no", List.of("Really", "Yes", "Maybe", "no")),
                Arguments.of("Wait... what?! No!! Fine.", List.of("Wait", "what", "No", "Fine")),
                Arguments.of("Wait… what", List.of("Wait", "what")),
                Arguments.of("Price is 3.50 euros. Done", List.of("Price is 3.50 euros", "Done")),
                Arguments.of("Version 1.2.3 is out!", List.of("Version 1.2.3 is out")),
                Arguments.of("Total 1,000.50. Next", List.of("Total 1,000.50", "Next")),
                Arguments.of("Ends with number 42. Next", List.of("Ends with number 42", "Next")),
                Arguments.of("Starts.5 not decimal", List.of("Starts", "5 not decimal")),
                Arguments.of("  Padded  .  Spaces  ", List.of("Padded", "Spaces")),
                Arguments.of("Line one.\nLine two.", List.of("Line one", "Line two")),
                Arguments.of("...!?;.", List.of()),
                Arguments.of("", List.of()));
    }
}
