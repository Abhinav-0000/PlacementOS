package com.placementos;

import com.placementos.service.SkillMatchingEngine;
import com.placementos.service.SkillMatchingEngine.AnalysisResult;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SkillMatchingEngineTest {

    private final SkillMatchingEngine engine = new SkillMatchingEngine();

    @Test
    void extractsCanonicalAliasesWithoutFalseSubstringMatches() {
        String resume = "Worked with Java, JS, ReactJS, SpringBoot, NodeJS, Postgres, MySQL, Docker, and C++.";

        var skills = engine.extractSkills(resume);

        assertThat(skills).contains(
                "Java",
                "JavaScript",
                "React",
                "Spring Boot",
                "Node.js",
                "PostgreSQL",
                "MySQL",
                "Docker",
                "C++"
        );
        assertThat(skills).doesNotContain("C", "CSS", "Go");
    }

    @Test
    void avoidsMatchingJavaScriptAsJavaWhenJavaIsAbsent() {
        var skills = engine.extractSkills("Frontend developer using JavaScript, ReactJS, HTML, and TailwindCSS.");

        assertThat(skills).contains("JavaScript", "React", "HTML", "Tailwind CSS");
        assertThat(skills).doesNotContain("Java", "C", "CSS");
    }

    @Test
    void matchesSkillsAndExtractsStrengthsRecommendationsAndHighlights() {
        String resume = """
                Education
                B.Tech Computer Science, 2026, CGPA 8.7

                Experience
                Backend Intern at FinTech Labs
                Reduced API latency by 40% using Redis caching.

                Projects
                PlacementOS - Built with Java, Spring Boot, MySQL, Docker, React.
                """;

        String jd = "Looking for Java, Spring Boot, MySQL, Docker, Kubernetes, and Kafka.";

        AnalysisResult result = engine.analyze(resume, jd);

        // 4 matched of 6 unique JD skills -> 66.7%
        assertThat(result.jobSkills()).containsExactlyInAnyOrder(
                "Java", "Spring Boot", "MySQL", "Docker", "Kubernetes", "Kafka"
        );
        assertThat(result.matchedSkills()).containsExactlyInAnyOrder("Java", "Spring Boot", "MySQL", "Docker");
        assertThat(result.missingSkills()).containsExactlyInAnyOrder("Kubernetes", "Kafka");
        assertThat(result.matchScore()).isEqualTo(66.7);
        assertThat(result.strengths()).isNotEmpty();
        assertThat(result.recommendations()).anyMatch(r -> r.contains("Kubernetes") && r.contains("Kafka"));
        assertThat(result.projectHighlights()).isNotEmpty();
        assertThat(result.educationHighlights()).isNotEmpty();
        assertThat(result.experienceHighlights()).isNotEmpty();
        assertThat(result.explanation()).contains("4 of 6");
        assertThat(result.scoreDisclaimer()).contains("not an actual ATS score");
    }

    @Test
    void handlesJobDescriptionWithNoRecognizedSkillsSafely() {
        String resume = "Java, Spring Boot, SQL, Git";
        String jd = "Seeking a collaborative graduate with strong communication and ownership mindset.";

        AnalysisResult result = engine.analyze(resume, jd);

        assertThat(result.matchScore()).isEqualTo(0.0);
        assertThat(result.jobSkills()).isEmpty();
        assertThat(result.matchedSkills()).isEmpty();
        assertThat(result.missingSkills()).isEmpty();
        assertThat(result.explanation()).contains("No recognized technical skills");
    }

    @Test
    void flagsMissingSectionsAndUnquantifiedBullets() {
        String resume = "Java Spring Boot MySQL Docker React TypeScript";
        String jd = "Java Spring Boot MySQL";

        AnalysisResult result = engine.analyze(resume, jd);

        assertThat(result.matchScore()).isEqualTo(100.0);
        assertThat(result.recommendations())
                .anyMatch(r -> r.contains("Projects"))
                .anyMatch(r -> r.contains("Experience"))
                .anyMatch(r -> r.contains("Education"))
                .anyMatch(r -> r.contains("measurable results"));
    }
}
