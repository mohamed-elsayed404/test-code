package grading;

import java.util.*;

public class Main {

    private static final GradingSystem system = new GradingSystem();
    private static final Administrator ADMIN = new Administrator("A001", "Admin",
    "admin@sbme.edu.eg", "01000000000");

// Main and main menu
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        try {
            system.loadFromFile("data");          // saved data from the last run
            System.out.println("Data loaded from the 'data' folder.");
        } catch (Exception e) {
            system.loadSampleData();              // first run: no saved files yet
            System.out.println("Sample data loaded.");
        }
        try {
            showMainMenu(sc);
        } catch (NoSuchElementException e) {
            System.out.println("\nInput closed. Goodbye!");
        }
        try {
            system.saveToFile("data");            // save everything when the program ends
            System.out.println("Data saved.");
        } catch (Exception e) {
            System.out.println("Could not save the data: " + e.getMessage());
        }
    }
    private static void showMainMenu(Scanner sc) {
        while (true) {
            System.out.println("\n1. Student   2. Instructor   3. Administrator   0. Exit");
            int role = readInt(sc, "Login as: ");
            if (role == 0) return;
            try {
                String id = login(sc, role);
                if (role == 1) studentMenu(sc, id);
                else if (role == 2) instructorMenu(sc, id);
                else adminMenu(sc);
            } catch (NoSuchElementException e) {
                throw e;
            } catch (Exception e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
    }

// Login and Student Menu
    private static int readInt(Scanner sc, String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                return Integer.parseInt(sc.nextLine().trim());
            } catch (NumberFormatException e) {
                System.out.println("Please enter a whole number.");
            }
        }
    }
    private static double readDouble(Scanner sc, String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                return Double.parseDouble(sc.nextLine().trim());
            } catch (NumberFormatException e) {
                System.out.println("Please enter a number.");
            }
        }
    }
    private static String readLine(Scanner sc, String prompt) {
        System.out.print(prompt);
        return sc.nextLine().trim();
    }
    private static String login(Scanner sc, int role) throws Exception {
        String id = readLine(sc, "Enter your ID: ");
        if (role == 1) system.getStudent(id);
        else if (role == 2) system.getInstructor(id);
        else if (role != 3 || !ADMIN.getId().equals(id)) throw new Exception("Invalid role or ID.");
        return id;
    }
    private static void studentMenu(Scanner sc, String id) {
        while (true) {
            System.out.println("\n1.My ID  2.Total/average  3.Course grade  4.Transcript  5.Register  6.Withdraw  7.My courses  0.Logout");
            int choice = readInt(sc, "Choose: ");
            if (choice == 0) return;
            try {
                switch (choice) {
                    case 1: System.out.println("Your ID: " + id); break;
                    case 2: System.out.printf(Locale.US, "Total: %.2f   Average: %.2f%n",
                            system.getTotalGrades(id), system.getAverageGrade(id)); break;
                    case 3: System.out.printf(Locale.US, "Grade: %.2f%n",
                            system.getCourseGrade(id, readLine(sc, "Course code: "))); break;
                    case 4: System.out.println(system.getStudentTranscript(id)); break;
                    case 5: showCourses(system.getAllCourses());
                            system.enrollStudent(id, readLine(sc, "Course code: "));
                            System.out.println("Registered."); break;
                    case 6: system.withdrawStudent(id, readLine(sc, "Course code: "));
                            System.out.println("Withdrawn."); break;
                    case 7: showCourses(system.getStudentCourses(id)); break;
                    default: System.out.println("Invalid choice.");
                }
            } catch (NoSuchElementException e) {
                throw e;
            } catch (Exception e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
    }

// Admin Menu
    private static void adminMenu(Scanner sc) {
        while (true) {
            System.out.println("\n1.Courses info  2.Add course  3.Delete course  4.Assign instructor  5.Students at risk  6.Save  7.Load  0.Logout");
            int choice = readInt(sc, "Choose: ");
            if (choice == 0) return;
            try {
                switch (choice) {
                    case 1: System.out.println(system.getAllCoursesInfo()); break;
                    case 2: system.addCourse(new Course(readLine(sc, "Course code: "), readLine(sc, "Title: ")));
                            System.out.println("Course added."); break;
                    case 3: system.deleteCourse(readLine(sc, "Course code: "));
                            System.out.println("Course deleted."); break;
                    case 4: system.assignInstructor(readLine(sc, "Instructor ID: "), readLine(sc, "Course code: "));
                            System.out.println("Instructor assigned."); break;
                    case 5: showStudents(system.getStudentsAtRisk()); break;
                    case 6: system.saveToFile("data"); System.out.println("Saved in folder 'data'."); break;
                    case 7: system.loadFromFile("data"); System.out.println("Loaded from folder 'data'."); break;
                    default: System.out.println("Invalid choice.");
                }
            } catch (NoSuchElementException e) {
                throw e;
            } catch (Exception e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
    }

//Instructor Menu
    private static void instructorMenu(Scanner sc, String id) {
        while (true) {
            System.out.println("\n1.My courses  2.Students in course  3.Set course grade  4.Set assessment mark  5.Statistics  6.Top students  0.Logout");
            int choice = readInt(sc, "Choose: ");
            if (choice == 0) return;
            try {
                if (choice == 1) {
                    showCourses(system.getCoursesOfInstructor(id));
                    continue;
                }
                if (choice < 1 || choice > 6) {
                    System.out.println("Invalid choice.");
                    continue;
                }
                String code = readLine(sc, "Course code: ");
                if (!system.isInstructorOf(id, code)) throw new Exception("You do not teach " + code + ".");
                switch (choice) {
                    case 2: showStudents(system.getStudentsInCourse(code)); break;
                    case 3: system.recordMark(readLine(sc, "Student ID: "), code, readDouble(sc, "Grade (0-100): "));
                            System.out.println("Saved."); break;
                    case 4: system.recordMark(readLine(sc, "Student ID: "), code,
                                    readLine(sc, "Assessment name: "), readDouble(sc, "Mark: "));
                            System.out.println("Saved."); break;
                    case 5: CourseStatistics stats = system.getCourseStatistics(code);
                            System.out.println(stats);
                            System.out.println(stats.getHistogram()); break;
                    case 6: showStudents(system.getTopStudents(code, readInt(sc, "How many? "))); break;
                }
            } catch (NoSuchElementException e) {
                throw e;
            } catch (Exception e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
    }

// Print Code with its Title (For Courses and Students)
    private static void showCourses(List<Course> list) {
        for (Course c : list) System.out.println("  " + c.getCode() + " - " + c.getTitle());
    }
    private static void showStudents(List<Student> list) {
        for (Student s : list) System.out.println("  " + s.getId() + " - " + s.getName());
    }
}