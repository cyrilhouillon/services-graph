package com.servicesgraph.core.analysis;

import com.servicesgraph.core.model.Node;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("PatternMatcher")
class PatternMatcherTest {

    @Nested
    @DisplayName("globToRegex")
    class GlobToRegexTests {

        @Test
        @DisplayName("should convert single star to non-dot matcher")
        void should_convert_single_star_to_non_dot_matcher() {
            String regex = PatternMatcher.globToRegex("*Test");

            assertThat("OrderTest").matches(regex);
            assertThat("Test").matches(regex);
            assertThat("com.example.Test").doesNotMatch(regex);
        }

        @Test
        @DisplayName("should convert double star to match across dots")
        void should_convert_double_star_to_match_across_dots() {
            String regex = PatternMatcher.globToRegex("**Test");

            assertThat("OrderTest").matches(regex);
            assertThat("com.example.OrderTest").matches(regex);
        }

        @Test
        @DisplayName("should escape dots")
        void should_escape_dots() {
            String regex = PatternMatcher.globToRegex("*Controller.*");

            assertThat("OrderController.create").matches(regex);
            assertThat("OrderControllerXcreate").doesNotMatch(regex);
        }

        @Test
        @DisplayName("should escape special regex chars")
        void should_escape_special_regex_chars() {
            String regex = PatternMatcher.globToRegex("method(*)");

            assertThat("method(arg)").matches(regex);
            assertThat("methodXarg)").doesNotMatch(regex);
        }
    }

    @Nested
    @DisplayName("compileGlobPatterns")
    class CompileGlobPatternsTests {

        @Test
        @DisplayName("should return empty list when null input")
        void should_return_empty_list_when_null_input() {
            List<Pattern> patterns = PatternMatcher.compileGlobPatterns(null);

            assertThat(patterns).isEmpty();
        }

        @Test
        @DisplayName("should return empty list when empty input")
        void should_return_empty_list_when_empty_input() {
            List<Pattern> patterns = PatternMatcher.compileGlobPatterns(List.of());

            assertThat(patterns).isEmpty();
        }

        @Test
        @DisplayName("should compile multiple patterns")
        void should_compile_multiple_patterns() {
            List<Pattern> patterns = PatternMatcher.compileGlobPatterns(
                    List.of("org.slf4j.**", "*Test"));

            assertThat(patterns).hasSize(2);
        }
    }

    @Nested
    @DisplayName("matchesAnyPattern")
    class MatchesAnyPatternTests {

        @Test
        @DisplayName("should match node by id")
        void should_match_node_by_id() {
            Node node = Node.builder()
                    .className("org.slf4j.Logger")
                    .methodName("info")
                    .methodDescriptor("(Ljava/lang/String;)V")
                    .build();

            List<Pattern> patterns = PatternMatcher.compileGlobPatterns(List.of("org.slf4j.**"));

            assertThat(PatternMatcher.matchesAnyPattern(node, patterns)).isTrue();
        }

        @Test
        @DisplayName("should match node by label")
        void should_match_node_by_label() {
            Node node = Node.builder()
                    .className("com.example.OrderController")
                    .methodName("create")
                    .methodDescriptor("()V")
                    .build();
            // Label will be "OrderController.create()"

            List<Pattern> patterns = PatternMatcher.compileGlobPatterns(List.of("*Controller.*"));

            assertThat(PatternMatcher.matchesAnyPattern(node, patterns)).isTrue();
        }

        @Test
        @DisplayName("should return false when no patterns match")
        void should_return_false_when_no_patterns_match() {
            Node node = Node.builder()
                    .className("com.example.Service")
                    .methodName("process")
                    .methodDescriptor("()V")
                    .build();

            List<Pattern> patterns = PatternMatcher.compileGlobPatterns(List.of("*Controller.*"));

            assertThat(PatternMatcher.matchesAnyPattern(node, patterns)).isFalse();
        }

        @Test
        @DisplayName("should return false when patterns list is empty")
        void should_return_false_when_patterns_list_is_empty() {
            Node node = Node.builder()
                    .className("com.example.Service")
                    .methodName("process")
                    .methodDescriptor("()V")
                    .build();

            assertThat(PatternMatcher.matchesAnyPattern(node, List.of())).isFalse();
        }
    }

    @Nested
    @DisplayName("matchesAny for string values")
    class MatchesAnyString {

        @Test
        @DisplayName("should match class name against single pattern")
        void should_match_when_class_name_matches_pattern() {
            List<Pattern> patterns = PatternMatcher.compileGlobPatterns(
                    List.of("com.example.**"));

            assertThat(PatternMatcher.matchesAny("com.example.OrderService", patterns)).isTrue();
        }

        @Test
        @DisplayName("should not match when no pattern matches")
        void should_not_match_when_no_pattern_matches() {
            List<Pattern> patterns = PatternMatcher.compileGlobPatterns(
                    List.of("com.example.**"));

            assertThat(PatternMatcher.matchesAny("org.other.Service", patterns)).isFalse();
        }

        @Test
        @DisplayName("should match with cross-package glob (**)")
        void should_match_cross_package_glob() {
            List<Pattern> patterns = PatternMatcher.compileGlobPatterns(
                    List.of("com.example.**"));

            assertThat(PatternMatcher.matchesAny("com.example.sub.deep.Service", patterns)).isTrue();
        }

        @Test
        @DisplayName("should match with single-segment glob (*)")
        void should_match_single_segment_glob() {
            List<Pattern> patterns = PatternMatcher.compileGlobPatterns(
                    List.of("com.example.*"));

            assertThat(PatternMatcher.matchesAny("com.example.Service", patterns)).isTrue();
            assertThat(PatternMatcher.matchesAny("com.example.sub.Service", patterns)).isFalse();
        }

        @Test
        @DisplayName("should return false for null value")
        void should_return_false_for_null_value() {
            List<Pattern> patterns = PatternMatcher.compileGlobPatterns(
                    List.of("com.example.**"));

            assertThat(PatternMatcher.matchesAny(null, patterns)).isFalse();
        }

        @Test
        @DisplayName("should return false for empty pattern list")
        void should_return_false_for_empty_patterns() {
            assertThat(PatternMatcher.matchesAny("com.example.Service", List.of())).isFalse();
        }

        @Test
        @DisplayName("should match multiple patterns (any match returns true)")
        void should_match_any_of_multiple_patterns() {
            List<Pattern> patterns = PatternMatcher.compileGlobPatterns(
                    List.of("com.example.**", "org.other.**"));

            assertThat(PatternMatcher.matchesAny("org.other.Service", patterns)).isTrue();
            assertThat(PatternMatcher.matchesAny("com.example.Foo", patterns)).isTrue();
            assertThat(PatternMatcher.matchesAny("net.unrelated.Bar", patterns)).isFalse();
        }
    }
}
