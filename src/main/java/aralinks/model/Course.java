package aralinks.model;

/** A subject a tutor can teach. Two courses are the same if their IDs match. */
public record Course(String courseId, String name, String category, String type) {

    public Course {
        if (courseId == null || courseId.isBlank() || name == null || name.isBlank()) {
            throw new IllegalArgumentException("Course ID and name required");
        }
    }

    public String getName() { return name; }
    public String getCategory() { return category; }
    public String getType() { return type; }

    @Override
    public String toString() {
        return name;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Course course && courseId.equals(course.courseId);
    }

    @Override
    public int hashCode() {
        return courseId.hashCode();
    }
}
