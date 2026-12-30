package com.placementos.service;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Deterministic, explainable skill-overlap and resume-analysis engine.
 * Requires no paid AI APIs or external API keys.
 *
 * Important: The computed matchScore measures skill keyword overlap between
 * the resume and job description. It is NOT a guaranteed ATS score or hiring probability.
 */
@Service
public class SkillMatchingEngine {

    public static final String SCORE_DISCLAIMER =
            "This score reflects deterministic skill-keyword overlap between your resume and the job description. " +
                    "It is not an actual ATS score, compatibility guarantee, or hiring probability.";

    private static final int MAX_SECTION_LINES = 5;
    private static final Pattern METRIC_PATTERN = Pattern.compile(
            "\\b\\d+(?:\\.\\d+)?\\s*(?:%|x|ms|s|k|m|\\+|users|requests|qps)(?![a-zA-Z])",
            Pattern.CASE_INSENSITIVE
    );

    private static final List<SkillRule> SKILL_RULES = List.of(
            // Programming Languages
            rule("Java", false, "java"),
            rule("Python", false, "python"),
            rule("JavaScript", false, "javascript", "js"),
            rule("TypeScript", false, "typescript", "ts"),
            rule("C++", false, "c++", "cpp"),
            rule("C#", false, "c#", "csharp"),
            rule("C", true, "C"),
            rule("Go", false, "golang"),
            rule("Go", true, "Go"),
            rule("Rust", false, "rust"),
            rule("Kotlin", false, "kotlin"),
            rule("Scala", false, "scala"),
            rule("SQL", false, "sql"),
            rule("HTML", false, "html", "html5"),
            rule("CSS", false, "css", "css3"),

            // Backend & Frontend Frameworks / Libraries
            rule("Spring Boot", false, "spring boot", "springboot"),
            rule("Spring Security", false, "spring security"),
            rule("Spring Data JPA", false, "spring data jpa", "jpa"),
            rule("Hibernate", false, "hibernate"),
            rule("Node.js", false, "node.js", "nodejs"),
            rule("Express.js", false, "express.js", "expressjs"),
            rule("Django", false, "django"),
            rule("Flask", false, "flask"),
            rule("FastAPI", false, "fastapi"),
            rule("React", false, "react", "reactjs", "react.js"),
            rule("Next.js", false, "next.js", "nextjs"),
            rule("Angular", false, "angular"),
            rule("Vue.js", false, "vue.js", "vuejs", "vue"),
            rule("Redux", false, "redux"),
            rule("Tailwind CSS", false, "tailwind css", "tailwindcss", "tailwind"),
            rule("Vite", false, "vite"),
            rule("REST APIs", false, "rest api", "rest apis", "restful"),
            rule("GraphQL", false, "graphql"),
            rule("gRPC", false, "grpc"),
            rule("Microservices", false, "microservices", "microservice"),
            rule("JWT", false, "jwt", "json web token"),
            rule("Kafka", false, "kafka", "apache kafka"),
            rule("RabbitMQ", false, "rabbitmq"),

            // Databases
            rule("MySQL", false, "mysql"),
            rule("PostgreSQL", false, "postgresql", "postgres"),
            rule("MongoDB", false, "mongodb", "mongo"),
            rule("Redis", false, "redis"),
            rule("SQLite", false, "sqlite"),
            rule("Oracle DB", false, "oracle db", "oracle database"),
            rule("Elasticsearch", false, "elasticsearch"),

            // Developer Tools & DevOps
            rule("Git", false, "git", "github", "gitlab"),
            rule("Docker", false, "docker", "containerization"),
            rule("Kubernetes", false, "kubernetes", "k8s"),
            rule("Maven", false, "maven"),
            rule("Gradle", false, "gradle"),
            rule("AWS", false, "aws", "amazon web services"),
            rule("Azure", false, "azure", "microsoft azure"),
            rule("GCP", false, "gcp", "google cloud"),
            rule("CI/CD", false, "ci/cd", "cicd"),
            rule("GitHub Actions", false, "github actions"),
            rule("Jenkins", false, "jenkins"),
            rule("Terraform", false, "terraform"),
            rule("Linux", false, "linux", "unix"),
            rule("Nginx", false, "nginx"),
            rule("Postman", false, "postman"),
            rule("Swagger / OpenAPI", false, "swagger", "openapi"),
            rule("JUnit", false, "junit"),
            rule("Mockito", false, "mockito"),

            // Core CS & Analytics
            rule("Data Structures & Algorithms", false, "data structures", "algorithms", "dsa"),
            rule("Object-Oriented Programming", false, "object-oriented", "oops", "oop"),
            rule("DBMS", false, "dbms", "database management"),
            rule("Operating Systems", false, "operating systems", "operating system"),
            rule("Computer Networks", false, "computer networks", "networking", "tcp/ip", "http"),
            rule("System Design", false, "system design", "low-level design", "high-level design", "lld", "hld"),
            rule("Multithreading", false, "multithreading", "concurrency"),
            rule("Design Patterns", false, "design patterns"),
            rule("Unit Testing", false, "unit testing", "unit tests", "integration testing", "tdd"),
            rule("Agile", false, "agile", "scrum"),
            rule("Pandas", false, "pandas"),
            rule("NumPy", false, "numpy"),
            rule("Power BI", false, "power bi", "powerbi"),
            rule("Tableau", false, "tableau"),
            rule("Excel", false, "excel", "microsoft excel"),
            rule("Machine Learning", false, "machine learning"),
            rule("Data Analysis", false, "data analysis", "data analytics"),
            rule("Apache Spark", false, "apache spark", "pyspark"),
            rule("ETL", false, "etl"),
            rule("Responsive Design", false, "responsive design", "responsive ui")
    );

    private static final Pattern EDUCATION_HEADER = Pattern.compile("^(education|academic background|academics|qualifications)\\b[:\\s]*$", Pattern.CASE_INSENSITIVE);
    private static final Pattern PROJECTS_HEADER = Pattern.compile("^(projects|academic projects|personal projects|key projects)\\b[:\\s]*$", Pattern.CASE_INSENSITIVE);
    private static final Pattern EXPERIENCE_HEADER = Pattern.compile("^(experience|work experience|internships|internship experience|employment)\\b[:\\s]*$", Pattern.CASE_INSENSITIVE);
    private static final Pattern OTHER_HEADER = Pattern.compile("^(skills|technical skills|certifications|achievements|awards|summary|objective|languages|interests|publications|extracurricular|positions of responsibility)\\b[:\\s]*$", Pattern.CASE_INSENSITIVE);

    public List<String> extractSkills(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        Set<String> found = new LinkedHashSet<>();
        for (SkillRule rule : SKILL_RULES) {
            if (rule.matches(text)) {
                found.add(rule.canonicalName());
            }
        }
        return List.copyOf(found);
    }

    public ResumeSections extractSections(String text) {
        List<String> education = new ArrayList<>();
        List<String> projects = new ArrayList<>();
        List<String> experience = new ArrayList<>();

        if (text == null || text.isBlank()) {
            return new ResumeSections(education, projects, experience);
        }

        String currentSection = null;
        for (String rawLine : text.split("\n")) {
            String line = rawLine.trim();
            if (line.isEmpty()) {
                continue;
            }

            if (line.length() <= 45) {
                if (EDUCATION_HEADER.matcher(line).matches()) {
                    currentSection = "EDUCATION";
                    continue;
                }
                if (PROJECTS_HEADER.matcher(line).matches()) {
                    currentSection = "PROJECTS";
                    continue;
                }
                if (EXPERIENCE_HEADER.matcher(line).matches()) {
                    currentSection = "EXPERIENCE";
                    continue;
                }
                if (OTHER_HEADER.matcher(line).matches()) {
                    currentSection = null;
                    continue;
                }
            }

            if (currentSection == null) {
                continue;
            }

            switch (currentSection) {
                case "EDUCATION" -> {
                    if (education.size() < MAX_SECTION_LINES) education.add(truncateLine(line));
                }
                case "PROJECTS" -> {
                    if (projects.size() < MAX_SECTION_LINES) projects.add(truncateLine(line));
                }
                case "EXPERIENCE" -> {
                    if (experience.size() < MAX_SECTION_LINES) experience.add(truncateLine(line));
                }
                default -> {
                    // ignore
                }
            }
        }

        return new ResumeSections(education, projects, experience);
    }

    public AnalysisResult analyze(String resumeText, String jobDescription) {
        List<String> resumeSkills = extractSkills(resumeText);
        List<String> jobSkills = extractSkills(jobDescription);
        ResumeSections sections = extractSections(resumeText);

        Set<String> resumeLower = new LinkedHashSet<>();
        for (String s : resumeSkills) {
            resumeLower.add(s.toLowerCase(Locale.ROOT));
        }

        List<String> matched = new ArrayList<>();
        List<String> missing = new ArrayList<>();

        for (String jdSkill : jobSkills) {
            if (resumeLower.contains(jdSkill.toLowerCase(Locale.ROOT))) {
                matched.add(jdSkill);
            } else {
                missing.add(jdSkill);
            }
        }

        double matchScore = jobSkills.isEmpty()
                ? 0.0
                : Math.round(((matched.size() * 1000.0) / jobSkills.size())) / 10.0;

        boolean hasMetrics = METRIC_PATTERN.matcher(resumeText == null ? "" : resumeText).find();
        List<String> strengths = buildStrengths(matched, jobSkills, sections, hasMetrics, resumeSkills.size());
        List<String> recommendations = buildRecommendations(matchScore, jobSkills, missing, sections, hasMetrics);
        String explanation = buildExplanation(matched.size(), jobSkills.size(), matchScore, resumeSkills.size());

        return new AnalysisResult(
                matchScore,
                matched,
                missing,
                resumeSkills,
                jobSkills,
                strengths,
                recommendations,
                sections.projects(),
                sections.education(),
                sections.experience(),
                explanation,
                SCORE_DISCLAIMER
        );
    }

    private String buildExplanation(int matchedCount, int jobSkillCount, double score, int resumeSkillCount) {
        if (jobSkillCount == 0) {
            return String.format(
                    "No recognized technical skills were found in the job description (%d skills detected in your resume). " +
                            "Include the technical requirements section to compute a meaningful skill-overlap percentage.",
                    resumeSkillCount
            );
        }
        return String.format(
                "Matched %d of %d unique recognized job-description skills (%.1f%% skill overlap). %d total technical skills were detected in your resume.",
                matchedCount,
                jobSkillCount,
                score,
                resumeSkillCount
        );
    }

    private List<String> buildStrengths(
            List<String> matched,
            List<String> jobSkills,
            ResumeSections sections,
            boolean hasMetrics,
            int totalResumeSkills
    ) {
        List<String> strengths = new ArrayList<>();

        if (!matched.isEmpty()) {
            int preview = Math.min(6, matched.size());
            strengths.add("Strong overlap on key job requirements: " + String.join(", ", matched.subList(0, preview)) + ".");
        }
        if (!jobSkills.isEmpty() && matched.size() == jobSkills.size()) {
            strengths.add("Your resume includes every recognized technical skill mentioned in this job description.");
        }
        if (!sections.projects().isEmpty()) {
            strengths.add("Dedicated Projects section detected, giving interviewers concrete work to discuss.");
        }
        if (!sections.experience().isEmpty()) {
            strengths.add("Experience/Internships section clearly labeled and parsed.");
        }
        if (hasMetrics) {
            strengths.add("Resume includes quantified outcomes (percentages, counts, or performance figures).");
        }
        if (strengths.isEmpty() && totalResumeSkills > 0) {
            strengths.add("Detected " + totalResumeSkills + " recognized technical skills in your resume.");
        }

        return strengths;
    }

    private List<String> buildRecommendations(
            double matchScore,
            List<String> jobSkills,
            List<String> missing,
            ResumeSections sections,
            boolean hasMetrics
    ) {
        List<String> recs = new ArrayList<>();

        if (jobSkills.isEmpty()) {
            recs.add("Paste the full technical requirements or preferred qualifications section from the job description so missing skills can be identified accurately.");
        } else if (!missing.isEmpty()) {
            int preview = Math.min(5, missing.size());
            recs.add("Address missing job skills only if you genuinely have experience or can build verifiable evidence for them: " +
                    String.join(", ", missing.subList(0, preview)) + ".");
            if (missing.size() > preview) {
                recs.add("Additional missing skills listed in the job description: " +
                        String.join(", ", missing.subList(preview, missing.size())) + ".");
            }
        } else {
            recs.add("Focus on aligning your project bullet descriptions with the responsibilities in the job description without exaggerating your role.");
        }

        if (!jobSkills.isEmpty() && matchScore < 50.0) {
            recs.add("Skill overlap is under 50%: prioritize closing the top 2–3 core gaps through hands-on projects or coursework rather than adding unverified keywords.");
        } else if (!jobSkills.isEmpty() && matchScore < 80.0) {
            recs.add("Solid overlap (50–79%): verify you use standard canonical skill names (e.g., JavaScript, Spring Boot, PostgreSQL) matching the job posting.");
        }

        if (sections.projects().isEmpty()) {
            recs.add("Add a clearly labeled 'Projects' section highlighting the tech stack and problem solved for each project.");
        }
        if (sections.experience().isEmpty()) {
            recs.add("If you have internships, freelance work, or campus engineering roles, add an 'Experience' section header.");
        }
        if (sections.education().isEmpty()) {
            recs.add("Include an 'Education' section with degree, institution, graduation year, and relevant coursework.");
        }
        if (!hasMetrics) {
            recs.add("Where truthful, add measurable results to project/experience bullets (e.g., latency reduced by 30%, 200+ users, 99.9% uptime).");
        }

        return recs;
    }

    private String truncateLine(String line) {
        return line.length() > 180 ? line.substring(0, 177) + "..." : line;
    }

    private static SkillRule rule(String canonicalName, boolean caseSensitive, String... aliases) {
        List<Pattern> patterns = new ArrayList<>();
        for (String alias : aliases) {
            String escaped = Pattern.quote(alias);
            // Boundary checks prevent "Java" matching "JavaScript" and "C" matching "C++"/"CSS",
            // while still matching skills followed by sentence punctuation like "Kafka." or "C++."
            String regex = "(?<![a-zA-Z0-9+#])" + escaped + "(?![a-zA-Z0-9+#])";
            int flags = caseSensitive ? 0 : Pattern.CASE_INSENSITIVE;
            patterns.add(Pattern.compile(regex, flags));
        }
        return new SkillRule(canonicalName, patterns);
    }

    private record SkillRule(String canonicalName, List<Pattern> patterns) {
        boolean matches(String text) {
            for (Pattern p : patterns) {
                if (p.matcher(text).find()) {
                    return true;
                }
            }
            return false;
        }
    }

    public record ResumeSections(
            List<String> education,
            List<String> projects,
            List<String> experience
    ) {
    }

    public record AnalysisResult(
            double matchScore,
            List<String> matchedSkills,
            List<String> missingSkills,
            List<String> resumeSkills,
            List<String> jobSkills,
            List<String> strengths,
            List<String> recommendations,
            List<String> projectHighlights,
            List<String> educationHighlights,
            List<String> experienceHighlights,
            String explanation,
            String scoreDisclaimer
    ) {
    }
}
