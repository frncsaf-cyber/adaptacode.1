package mx.adaptacode.entity;

public enum CourseLevel {
    LOW("Bajo"),
    MEDIUM("Medio"),
    HIGH("Alto");

    private final String label;

    CourseLevel(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public static CourseLevel fromPlacementScore(int score) {
        if (score <= 4) {
            return LOW;
        }
        if (score <= 7) {
            return MEDIUM;
        }
        return HIGH;
    }
}
