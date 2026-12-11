package grading;

import java.io.IOException;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.*;

//Connects the classes.
// Depend on: Enrollment.getOverallGrade() (Double, null if not set), StatisticsManager, StudentQueryManager, SampleDataFactory.
public class GradingSystem {
    private HashMap<String, Student> students = new LinkedHashMap<>();
    private HashMap<String, Instructor> instructors = new LinkedHashMap<>();
    private HashMap<String, Course> courses = new LinkedHashMap<>();
    private ArrayList<Enrollment> enrollments = new ArrayList<>();
//Getters
    public Student getStudent(String id) throws StudentNotFoundException {
        if (!students.containsKey(id)) throw new StudentNotFoundException("Student " + id + " not found.");
        return students.get(id);
    }
    public Instructor getInstructor(String id) throws InstructorNotFoundException {
        if (!instructors.containsKey(id)) throw new InstructorNotFoundException("Instructor " + id + " not found.");
        return instructors.get(id);
    }
    public Course getCourse(String code) throws CourseNotFoundException {
        if (!courses.containsKey(code)) throw new CourseNotFoundException("Course " + code + " not found.");
        return courses.get(code);
    }
    public ArrayList<Student> getAllStudents() { return new ArrayList<>(students.values()); }
    public ArrayList<Instructor> getAllInstructors() { return new ArrayList<>(instructors.values()); }
    public ArrayList<Course> getAllCourses() { return new ArrayList<>(courses.values()); }
//Add, Edit, Delete
    public void addStudent(Student s) {
        if (students.containsKey(s.getId())) throw new IllegalArgumentException("Student " + s.getId() + " already exists.");
        students.put(s.getId(), s);
    }
    public void editStudent(String id, String name, String email, String phone) throws StudentNotFoundException {
        Student s = getStudent(id);
        s.setName(name);
        s.setEmail(email);
        s.setPhone(phone);
    }
    public void addInstructor(Instructor i) {
        if (instructors.containsKey(i.getId())) throw new IllegalArgumentException("Instructor " + i.getId() + " already exists.");
        instructors.put(i.getId(), i);
    }
    public void editInstructor(String id, String name, String email, String phone, AcademicTitle title, String department) 
    throws InstructorNotFoundException {
        Instructor i = getInstructor(id);
        i.setName(name);
        i.setEmail(email);
        i.setPhone(phone);
        i.setTitle(title);
        i.setDepartment(department);
    }
    public void addCourse(Course c) {
        if (courses.containsKey(c.getCode())) throw new IllegalArgumentException("Course " + c.getCode() + " already exists.");
        courses.put(c.getCode(), c);
    }
    public void editCourse(String code, String title) throws CourseNotFoundException {
        getCourse(code).setTitle(title);
    }

    public void deleteCourse(String code) throws CourseNotFoundException {
        Course c = getCourse(code);
        for (int i = enrollments.size() - 1; i >= 0; i--) {
            Enrollment e = enrollments.get(i);
            if (e.getCourseCode().equals(code)) {
                students.get(e.getStudentId()).removeCourse(code);
                enrollments.remove(i);
            }
        }
        if (c.getInstructor() != null) c.getInstructor().removeCourse(code);
        courses.remove(code);
    }

    // ---------- registration ----------
    public void assignInstructor(String instructorId, String courseCode)
            throws InstructorNotFoundException, CourseNotFoundException {
        Instructor inst = getInstructor(instructorId);
        Course c = getCourse(courseCode);
        if (c.getInstructor() != null) c.getInstructor().removeCourse(courseCode); // take it from the old one
        c.setInstructor(inst);
        inst.addCourse(courseCode);
    }

    public void enrollStudent(String studentId, String courseCode)
            throws StudentNotFoundException, CourseNotFoundException, EnrollmentException {
        Student s = getStudent(studentId);
        getCourse(courseCode);
        if (findEnrollment(studentId, courseCode) != null)
            throw new EnrollmentException("Student " + studentId + " is already registered in " + courseCode + ".");
        enrollments.add(new Enrollment(studentId, courseCode));
        s.addCourse(courseCode);
    }

    public void withdrawStudent(String studentId, String courseCode)
            throws StudentNotFoundException, CourseNotFoundException, EnrollmentException {
        Student s = getStudent(studentId);
        Course c = getCourse(courseCode);
        Enrollment e = requireEnrollment(studentId, courseCode);
        if (!c.canWithdraw())
            throw new EnrollmentException("The deadline to withdraw from " + courseCode + " (" + c.getWithdrawDeadline() + ") has passed.");
        enrollments.remove(e);
        s.removeCourse(courseCode);
    }

    // ---------- grades ----------
    public void recordMark(String studentId, String courseCode, double mark) throws StudentNotFoundException,
            CourseNotFoundException, InvalidMarkException, EnrollmentException {
        getStudent(studentId);
        getCourse(courseCode);
        if (!(mark >= 0 && mark <= 100)) throw new InvalidMarkException("Invalid mark " + mark + ". It must be between 0 and 100.");
        requireEnrollment(studentId, courseCode).setOverallGrade(mark);
    }

    public void recordMark(String studentId, String courseCode, String assessmentName, double mark)
            throws StudentNotFoundException, CourseNotFoundException, InvalidMarkException, EnrollmentException {
        getStudent(studentId);
        Assessment a = getCourse(courseCode).getAssessment(assessmentName);
        if (a == null) throw new InvalidMarkException("Course " + courseCode + " has no assessment '" + assessmentName + "'.");
        if (!(mark >= 0 && mark <= a.getMaxScore()))
            throw new InvalidMarkException("Invalid mark " + mark + ". It must be between 0 and " + a.getMaxScore() + ".");
        requireEnrollment(studentId, courseCode).setMark(assessmentName, mark);
    }

    public double getCourseGrade(String studentId, String courseCode)
            throws StudentNotFoundException, CourseNotFoundException, EnrollmentException {
        getStudent(studentId);
        Course c = getCourse(courseCode);
        return requireEnrollment(studentId, courseCode).getFinalScore(c);
    }

    public double getTotalGrades(String studentId) throws StudentNotFoundException {
        getStudent(studentId);
        return totalOf(studentId);
    }

    public double getAverageGrade(String studentId) throws StudentNotFoundException {
        getStudent(studentId);
        return averageOf(studentId);
    }

    public ArrayList<Course> getStudentCourses(String studentId) throws StudentNotFoundException {
        getStudent(studentId);
        ArrayList<Course> list = new ArrayList<>();
        for (Enrollment e : enrollments)
            if (e.getStudentId().equals(studentId)) list.add(courses.get(e.getCourseCode()));
        return list;
    }

    public String getStudentTranscript(String studentId) throws StudentNotFoundException {
        String text = "Transcript of " + getStudent(studentId).getName() + " (ID: " + studentId + ")\n";
        for (Enrollment e : enrollments) {
            if (!e.getStudentId().equals(studentId)) continue;
            Course c = courses.get(e.getCourseCode());
            text += c.getCode() + "  " + c.getTitle() + ": ";
            text += e.isGraded() ? f(e.getFinalScore(c)) + " (" + e.getLetterGrade(c) + ")" : "not graded yet";
            text += "\n";
        }
        return text + "Total: " + f(totalOf(studentId)) + "   Average: " + f(averageOf(studentId)) + "\n";
    }

    // ---------- statistics and queries (Member 4) ----------
    public CourseStatistics getCourseStatistics(String courseCode) throws CourseNotFoundException {
        return StatisticsManager.calculate(getCourse(courseCode), enrollments);
    }

    public ArrayList<Student> getTopStudents(String courseCode, int n) throws CourseNotFoundException {
        getCourse(courseCode);
        return StudentQueryManager.getTopStudents(courseCode, n, courses, enrollments, students);
    }

    public ArrayList<Student> getStudentsAtRisk() {
        return StudentQueryManager.getStudentsAtRisk(courses, enrollments, students);
    }

    public ArrayList<Student> getStudentsInCourse(String courseCode) throws CourseNotFoundException {
        getCourse(courseCode);
        return StudentQueryManager.getStudentsInCourse(courseCode, enrollments, students);
    }

    public ArrayList<Course> getCoursesOfInstructor(String instructorId) throws InstructorNotFoundException {
        getInstructor(instructorId);
        return StudentQueryManager.getCoursesOfInstructor(instructorId, courses);
    }

    public boolean isInstructorOf(String instructorId, String courseCode) {
        return StudentQueryManager.isInstructorOf(instructorId, courseCode, courses);
    }

    public String getAllCoursesInfo() {
        return StudentQueryManager.getAllCoursesInfo(courses, enrollments);
    }

    public ArrayList<Student> getStudentsSortedByName() {
        return StudentQueryManager.sortByName(students);
    }

    public ArrayList<Student> getStudentsSortedByAverage() {
        return StudentQueryManager.sortByAverage(students, courses, enrollments);
    }

    // ---------- sample data (Member 2) ----------
    public void loadSampleData() {
        students.clear();
        instructors.clear();
        courses.clear();
        enrollments.clear();
        SampleDataFactory.loadSampleData(this);
    }

    // ---------- save / load (bonus) ----------
    // 4 CSV files inside the folder "path". Commas inside the text are replaced by spaces when saving.
    public void saveToFile(String path) throws IOException {
        Path dir = Paths.get(path);
        Files.createDirectories(dir);
        List<String> st = new ArrayList<>(), in = new ArrayList<>(), co = new ArrayList<>(), en = new ArrayList<>();

        for (Student s : students.values()) st.add(row(s.getId(), s.getName(), s.getEmail(), s.getPhone()));
        for (Instructor i : instructors.values())
            in.add(row(i.getId(), i.getName(), i.getEmail(), i.getPhone(), "" + i.getTitle(), i.getDepartment()));
        for (Course c : courses.values()) {
            co.add(row("COURSE", c.getCode(), c.getTitle(), c.getWithdrawDeadline() == null ? "" : "" + c.getWithdrawDeadline(),
                    c.getInstructor() == null ? "" : c.getInstructor().getId()));
            for (Assessment a : c.getAssessments())
                co.add(row("ASSESSMENT", c.getCode(), a.getName(), "" + a.getType(), "" + a.getMaxScore(), "" + a.getWeight()));
        }
        for (Enrollment e : enrollments) {
            Double overall = e.getOverallGrade();
            en.add(row("ENROLLMENT", e.getStudentId(), e.getCourseCode(), overall == null ? "" : "" + overall));
            for (Assessment a : courses.get(e.getCourseCode()).getAssessments())
                if (e.getMark(a.getName()) != null)
                    en.add(row("MARK", e.getStudentId(), e.getCourseCode(), a.getName(), "" + e.getMark(a.getName())));
        }
        Files.write(dir.resolve("students.csv"), st);
        Files.write(dir.resolve("instructors.csv"), in);
        Files.write(dir.resolve("courses.csv"), co);
        Files.write(dir.resolve("enrollments.csv"), en);
    }

    // If anything is wrong in the files, the old data is put back and an IOException is thrown.
    public void loadFromFile(String path) throws IOException {
        Path dir = Paths.get(path);
        HashMap<String, Student> oldStudents = students;
        HashMap<String, Instructor> oldInstructors = instructors;
        HashMap<String, Course> oldCourses = courses;
        ArrayList<Enrollment> oldEnrollments = enrollments;
        students = new LinkedHashMap<>();
        instructors = new LinkedHashMap<>();
        courses = new LinkedHashMap<>();
        enrollments = new ArrayList<>();

        String file = "";
        try {
            file = "students.csv";
            for (String[] f : rows(dir, file)) addStudent(new Student(f[0], f[1], f[2], f[3]));

            file = "instructors.csv";
            for (String[] f : rows(dir, file))
                addInstructor(new Instructor(f[0], f[1], f[2], f[3], AcademicTitle.valueOf(f[4]), f[5]));

            file = "courses.csv";
            for (String[] f : rows(dir, file)) {
                if (f[0].equals("COURSE")) {
                    addCourse(f[3].isEmpty() ? new Course(f[1], f[2]) : new Course(f[1], f[2], LocalDate.parse(f[3])));
                    if (!f[4].isEmpty()) assignInstructor(f[4], f[1]);
                } else {
                    getCourse(f[1]).addAssessment(new Assessment(f[2], AssessmentType.valueOf(f[3]),
                            Double.parseDouble(f[4]), Double.parseDouble(f[5])));
                }
            }

            file = "enrollments.csv";
            for (String[] f : rows(dir, file)) {
                if (f[0].equals("ENROLLMENT")) {
                    enrollStudent(f[1], f[2]);
                    if (!f[3].isEmpty()) findEnrollment(f[1], f[2]).setOverallGrade(Double.parseDouble(f[3]));
                } else {
                    findEnrollment(f[1], f[2]).setMark(f[3], Double.parseDouble(f[4]));
                }
            }
        } catch (Exception e) {
            students = oldStudents;
            instructors = oldInstructors;
            courses = oldCourses;
            enrollments = oldEnrollments;
            throw new IOException("Problem in " + file + ": " + e.getMessage(), e);
        }
    }

    // ---------- small helpers ----------
    private Enrollment findEnrollment(String studentId, String courseCode) {
        for (Enrollment e : enrollments)
            if (e.getStudentId().equals(studentId) && e.getCourseCode().equals(courseCode)) return e;
        return null;
    }

    private Enrollment requireEnrollment(String studentId, String courseCode) throws EnrollmentException {
        Enrollment e = findEnrollment(studentId, courseCode);
        if (e == null) throw new EnrollmentException("Student " + studentId + " is not registered in " + courseCode + ".");
        return e;
    }

    private double totalOf(String studentId) {
        double total = 0;
        for (Enrollment e : enrollments)
            if (e.getStudentId().equals(studentId)) total += e.getFinalScore(courses.get(e.getCourseCode()));
        return total;
    }

    private double averageOf(String studentId) {
        int n = 0;
        for (Enrollment e : enrollments)
            if (e.getStudentId().equals(studentId)) n++;
        return n == 0 ? 0 : totalOf(studentId) / n;
    }

    private static String f(double number) {
        return String.format(Locale.US, "%.2f", number);
    }

    private static String row(String... fields) {
        for (int i = 0; i < fields.length; i++) fields[i] = fields[i].replace(",", " ").replace("\n", " ");
        return String.join(",", fields);
    }

    private static List<String[]> rows(Path dir, String file) throws IOException {
        List<String[]> list = new ArrayList<>();
        for (String line : Files.readAllLines(dir.resolve(file)))
            if (!line.trim().isEmpty()) list.add(line.split(",", -1));
        return list;
    }
}