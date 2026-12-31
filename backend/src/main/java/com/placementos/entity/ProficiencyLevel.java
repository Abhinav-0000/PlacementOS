package com.placementos.entity;

/**
 * Standardized 0–4 proficiency scale shared across role requirements,
 * self-assessments, evidence levels, and roadmap targets.
 */
public enum ProficiencyLevel {
    NONE(0, "None", "No familiarity yet"),
    AWARENESS(1, "Awareness", "Understands core concepts and terminology"),
    BEGINNER(2, "Beginner", "Can apply fundamentals with guidance or documentation"),
    INTERMEDIATE(3, "Intermediate", "Can apply independently in projects and interviews"),
    ADVANCED(4, "Advanced", "Strong depth, trade-offs, and production-ready fluency");

    private final int code;
    private final String label;
    private final String description;

    ProficiencyLevel(int code, String label, String description) {
        this.code = code;
        this.label = label;
        this.description = description;
    }

    public int getCode() {
        return code;
    }

    public String getLabel() {
        return label;
    }

    public String getDescription() {
        return description;
    }

    public static ProficiencyLevel fromCode(int code) {
        for (ProficiencyLevel level : values()) {
            if (level.code == code) {
                return level;
            }
        }
        throw new IllegalArgumentException("Proficiency level must be between 0 and 4, got: " + code);
    }
}
