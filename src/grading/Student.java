package grading;
import java.util.ArrayList;
public class Student extends Person {
    private ArrayList<String> registeredCourses;
    public Student(String id, String name, String email, String phone) {
        super(id, name, email, phone);
        this.registeredCourses = new ArrayList<>();
    }
    @Override
    public Role getRole() { return Role.STUDENT; }
    public ArrayList<String> getRegisteredCourses() { return registeredCourses; }
    public void addCourse(String code) {
        if (!registeredCourses.contains(code)) registeredCourses.add(code);
    }
    public void removeCourse(String code) { registeredCourses.remove(code); }
    public boolean isRegisteredIn(String code) { return registeredCourses.contains(code); }
}