package com.mytutorial.onlineexammodule;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableAsync;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@SpringBootApplication
@EnableAsync
public class OnlineExamModuleApplication {

    public static void main(String[] args) {
        SpringApplication.run(OnlineExamModuleApplication.class, args);
    }

    @Bean
    CommandLineRunner initDatabase(UserRepository userRepository,
                                   AdminRepository adminRepository,
                                   ExamRepository examRepository,
                                   QuestionRepository questionRepository,
                                   AnnouncementRepository announcementRepository,
                                   AuditLogRepository auditLogRepository) {
        return args -> {
            if (userRepository.findByUsername("munib_se") == null) {
                User student = new User();
                student.setUsername("munib_se");
                student.setPassword("password123");
                student.setEmail("abdulmunib42006@gmail.com");
                student.setFullName("Abdul Munib");
                student.setDepartment("Software Engineering");
                student.setRegistrationNumber("FUI-SE-2026-041");
                student.setTargetUniversity("Foundation University Islamabad");
                student.setBirthDate(LocalDate.of(2004, 2, 6));
                student.setBio("Software Engineering undergraduate focused on enterprise Java & cloud architecture.");
                userRepository.save(student);
            }

            if (adminRepository.findByUsername("admin") == null) {
                Admin admin = new Admin();
                admin.setUsername("admin");
                admin.setPassword("admin123");
                admin.setEmail("admin@nexa.com");
                adminRepository.save(admin);
            }

            if (announcementRepository.count() == 0) {
                announcementRepository.saveAll(List.of(
                        new Announcement(
                                "Welcome to NexaAssess Enterprise Portal",
                                "The upgraded assessment platform is now live with live proctoring, question palettes, instant answer reviews, verified transcripts, and Dark Mode.",
                                "IMPORTANT",
                                "System Admin"
                        ),
                        new Announcement(
                                "Spring 2027 Entry Test Registrations Open",
                                "Candidates applying for partner university BS Software Engineering & CS entry tests can now generate instant printable Admit Cards from the Entry Tests Hub.",
                                "INFO",
                                "Admissions Office"
                        ),
                        new Announcement(
                                "Academic Integrity & Tab-Switch Monitoring",
                                "All proctored assessments actively monitor tab switches and window focus changes. More than 3 violations will automatically flag the attempt for faculty review.",
                                "URGENT",
                                "Examination Controller"
                        )
                ));
            }

            if (examRepository.count() == 0) {
                Exam javaExam = ExamFactory.createExam(
                        "UNIVERSITY_EXAM",
                        "Enterprise Java & Spring Boot Final",
                        "Comprehensive assessment covering OOP, Design Patterns, Spring MVC, JPA/Hibernate, and Multithreading.",
                        25, "Foundation University", null,
                        "Software Engineering", "HARD", 50, false, true, true, 3,
                        "Contains 5 high-impact questions. Keyboard shortcuts (A-D, N/P, F) are enabled."
                );
                examRepository.save(javaExam);
                saveQ(questionRepository, javaExam, "Which design pattern centralizes object creation logic without exposing instantiation details?",
                        "Observer Pattern", "Factory Pattern", "Adapter Pattern", "Decorator Pattern", "B",
                        "Design Patterns", "MEDIUM", 1,
                        "The Factory Pattern encapsulates object creation and returns instances based on parameters or configuration.");
                saveQ(questionRepository, javaExam, "Which Spring annotation enables asynchronous execution of @Async methods on background threads?",
                        "@EnableScheduling", "@EnableAsync", "@EnableCaching", "@EnableWebMvc", "B",
                        "Concurrency", "EASY", 1,
                        "@EnableAsync activates Spring's proxy-based asynchronous method execution capability.");
                saveQ(questionRepository, javaExam, "In Spring Data JPA, what does 'ddl-auto=update' do at application startup?",
                        "Drops all existing tables and recreates them", "Validates schema without changing anything",
                        "Updates the schema to match entities while preserving existing data", "Disables Hibernate SQL generation", "C",
                        "JPA & Hibernate", "MEDIUM", 1,
                        "update compares entity mappings with the database and applies additive schema changes safely.");
                saveQ(questionRepository, javaExam, "Which HTTP status code indicates a resource was successfully created?",
                        "200 OK", "201 Created", "204 No Content", "302 Found", "B",
                        "REST APIs", "EASY", 1,
                        "201 Created signals that the request succeeded and resulted in one or more new resources being created.");
                saveQ(questionRepository, javaExam, "Which design pattern allows swapping algorithms like grading rules at runtime?",
                        "Strategy Pattern", "Singleton Pattern", "Prototype Pattern", "Proxy Pattern", "A",
                        "Design Patterns", "EASY", 1,
                        "The Strategy Pattern defines a family of algorithms, encapsulates each one, and makes them interchangeable.");

                Exam dsaExam = ExamFactory.createExam(
                        "UNIVERSITY_EXAM",
                        "Data Structures & Algorithms Assessment",
                        "Core algorithmic thinking covering time complexity, trees, graphs, hashing, and dynamic programming.",
                        20, "Foundation University", null,
                        "Computer Science", "MEDIUM", 50, false, true, true, 5,
                        "Focus on Big-O complexity and optimal data structure selection."
                );
                examRepository.save(dsaExam);
                saveQ(questionRepository, dsaExam, "What is the average-case time complexity of searching in a balanced Binary Search Tree?",
                        "O(1)", "O(log n)", "O(n)", "O(n log n)", "B",
                        "Trees", "EASY", 1,
                        "A balanced BST halves the search space at each comparison, giving O(log n) lookup time.");
                saveQ(questionRepository, dsaExam, "Which data structure is used internally by Breadth-First Search (BFS)?",
                        "Stack", "Queue", "Priority Queue", "Disjoint Set", "B",
                        "Graphs", "EASY", 1,
                        "BFS explores neighbors level-by-level using a FIFO Queue.");
                saveQ(questionRepository, dsaExam, "Which sorting algorithm guarantees O(n log n) time in the worst case?",
                        "Quick Sort", "Insertion Sort", "Merge Sort", "Bubble Sort", "C",
                        "Sorting", "MEDIUM", 1,
                        "Merge Sort consistently splits and merges arrays in O(n log n) worst-case time.");
                saveQ(questionRepository, dsaExam, "Which technique solves overlapping subproblems by caching results?",
                        "Greedy Method", "Dynamic Programming", "Backtracking", "Branch and Bound", "B",
                        "Dynamic Programming", "MEDIUM", 1,
                        "Dynamic Programming stores solutions to subproblems via memoization or tabulation to avoid redundant computation.");

                Exam entryTest = ExamFactory.createExam(
                        "ENTRY_TEST",
                        "BS Software Engineering Admission Test 2027",
                        "Official university entry test covering analytical reasoning, quantitative math, and basic computing.",
                        30, "Foundation University Islamabad", LocalDateTime.now().plusDays(14).withHour(10).withMinute(0),
                        "Admissions", "MEDIUM", 60, true, true, true, 1,
                        "Note: Negative marking (-0.25 per wrong answer) is enabled for this official admission test."
                );
                examRepository.save(entryTest);
                saveQ(questionRepository, entryTest, "If 3x + 7 = 22, what is the value of x?",
                        "3", "4", "5", "6", "C",
                        "Quantitative", "EASY", 1,
                        "Subtract 7 from both sides: 3x = 15, therefore x = 5.");
                saveQ(questionRepository, entryTest, "Which number comes next in the sequence: 2, 6, 12, 20, 30, ...?",
                        "40", "42", "44", "36", "B",
                        "Analytical", "MEDIUM", 1,
                        "Differences are +4, +6, +8, +10, so the next difference is +12: 30 + 12 = 42.");
                saveQ(questionRepository, entryTest, "What does SQL stand for?",
                        "Structured Query Language", "Simple Question Language", "System Quality Logic", "Standard Queue Library", "A",
                        "Computing", "EASY", 1,
                        "SQL stands for Structured Query Language, used to manage relational databases.");
                saveQ(questionRepository, entryTest, "In binary, what is the decimal value of 1011?",
                        "9", "10", "11", "13", "C",
                        "Computing", "EASY", 1,
                        "1×8 + 0×4 + 1×2 + 1×1 = 11.");

                Exam certExam = ExamFactory.createExam(
                        "CERTIFICATION",
                        "Cloud Architecture & DevOps Practitioner",
                        "Industry-ready certification mock covering containers, CI/CD, microservices, and cloud security.",
                        20, "NexaAssess Academy", null,
                        "Cloud & DevOps", "HARD", 70, false, true, true, 3,
                        "Minimum 70% score required to earn the verified NexaAssess Practitioner Certificate."
                );
                examRepository.save(certExam);
                saveQ(questionRepository, certExam, "What is the primary benefit of containerization with Docker?",
                        "Replaces operating system kernels", "Provides consistent runtime environments across dev and prod",
                        "Eliminates the need for networking", "Compiles JavaScript faster", "B",
                        "Containers", "EASY", 1,
                        "Containers package code and dependencies together so apps run identically everywhere.");
                saveQ(questionRepository, certExam, "Which principle ensures a microservice handles failure of a dependent service gracefully?",
                        "Circuit Breaker", "Single Table Inheritance", "Busy Waiting", "Global Locking", "A",
                        "Microservices", "MEDIUM", 1,
                        "The Circuit Breaker pattern stops cascading failures by failing fast when downstream services are unhealthy.");
                saveQ(questionRepository, certExam, "What does the 'CD' in CI/CD commonly stand for?",
                        "Code Deletion", "Continuous Delivery / Deployment", "Central Database", "Container Debugging", "B",
                        "DevOps", "EASY", 1,
                        "CI/CD stands for Continuous Integration and Continuous Delivery or Deployment.");

                Exam practiceExam = ExamFactory.createExam(
                        "PRACTICE_MOCK",
                        "Web Engineering Quick Practice Lab",
                        "Ungraded sandbox quiz to explore the NexaAssess exam engine, timer, navigator, and instant explanations.",
                        15, "NexaAssess Practice Lab", null,
                        "Web Development", "EASY", 50, false, false, false, 99,
                        "Relaxed practice mode with unlimited attempts and zero proctoring penalties."
                );
                examRepository.save(practiceExam);
                saveQ(questionRepository, practiceExam, "Which HTML element is best suited for main navigation links?",
                        "<div>", "<nav>", "<span>", "<section>", "B",
                        "HTML5", "EASY", 1,
                        "Semantic <nav> tags improve accessibility and clarify site navigation structure.");
                saveQ(questionRepository, practiceExam, "Which CSS layout module is ideal for two-dimensional rows and columns?",
                        "CSS Grid", "Float", "Inline-block", "Position Fixed", "A",
                        "CSS3", "EASY", 1,
                        "CSS Grid is designed for complex two-dimensional layouts.");
                saveQ(questionRepository, practiceExam, "Which JavaScript API persists key-value strings across browser sessions?",
                        "console.log", "localStorage", "document.write", "Math.random", "B",
                        "JavaScript", "EASY", 1,
                        "localStorage stores persistent string key-value pairs in the browser.");
            }

            if (auditLogRepository.count() == 0) {
                auditLogRepository.save(new AuditLog("SYSTEM", "SYSTEM", "STARTUP",
                        "NexaAssess Enterprise Portal initialized with upgraded schema and design patterns."));
            }
        };
    }

    private void saveQ(QuestionRepository repo, Exam exam, String content,
                       String a, String b, String c, String d, String correct,
                       String topic, String difficulty, int marks, String explanation) {
        Question q = new Question();
        q.setExam(exam);
        q.setContent(content);
        q.setOptionA(a);
        q.setOptionB(b);
        q.setOptionC(c);
        q.setOptionD(d);
        q.setCorrectAnswer(correct);
        q.setTopic(topic);
        q.setDifficulty(difficulty);
        q.setMarks(marks);
        q.setExplanation(explanation);
        repo.save(q);
    }
}
