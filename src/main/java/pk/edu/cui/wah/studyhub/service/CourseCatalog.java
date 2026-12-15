package pk.edu.cui.wah.studyhub.service;

import pk.edu.cui.wah.studyhub.model.Course;

import java.util.ArrayList;

/**
 * The BS Computer Science course list. Codes marked * had no code in your list, so they are provisional:
 * replace them with the real ones from your scheme of studies.
 */
public class CourseCatalog {
    public ArrayList<Course> courses = new ArrayList<>();

    // category numbers: 0 core, 1 elective, 2 math/science, 3 general education, 4 internship/capstone
    public CourseCatalog() {
        add("CSC103", "Programming Fundamentals", 4, 1, 0);
        add("CSC241", "Object Oriented Programming", 4, 2, 0);
        add("CSC211", "Data Structures", 4, 3, 0);
        add("CSC325", "Computer Organization and Assembly Language", 3, 3, 0);
        add("CSC270", "Database Systems", 4, 4, 0);
        add("CSC291", "Software Engineering", 3, 4, 0);
        add("CSC301", "Design and Analysis of Algorithms", 3, 5, 0);
        add("CSC323", "Operating Systems", 4, 5, 0);
        add("CSC275", "Computer Networks", 4, 5, 0);
        add("EEE240", "Fundamentals of Digital Logic Design", 3, 5, 0);
        add("CSC262", "Artificial Intelligence", 3, 6, 0);
        add("CSC232", "Information Security", 3, 6, 0);

        add("CSC336", "Web Technologies", 3, 5, 1);                       // *
        add("CSC436", "Advanced Web Technologies", 3, 7, 1);              // *
        add("CSC337", "Advanced Programming", 3, 5, 1);                   // *
        add("CSC441", "Distributed Database Systems", 3, 7, 1);           // *
        add("CSC442", "Distributed Data Processing", 3, 7, 1);            // *
        add("CSC391", "Software Testing and Quality Assurance", 3, 6, 1); // *
        add("CSC447", "DevOps for Cloud Computing", 3, 7, 1);             // *
        add("CSC354", "Computer Graphics", 3, 6, 1);                      // *
        add("CSC355", "Pattern Recognition", 3, 7, 1);                    // *
        add("CSC361", "Game Design", 3, 6, 1);                            // *
        add("CSC362", "Game Development", 3, 6, 1);                       // *
        add("CSC461", "Game Engine Development", 3, 7, 1);                // *
        add("CSC462", "Mobile Games and Entertainment", 3, 8, 1);         // *
        add("CSC365", "Video Production Techniques", 3, 6, 1);            // *
        add("CSC471", "Blockchain Technology", 3, 8, 1);                  // *
        add("CSC472", "Quantum Computing", 3, 8, 1);                      // *
        add("CSC473", "Robotics", 3, 8, 1);                               // *
        add("CSC343", "Numerical Computing", 3, 6, 1);                    // *
        add("MGT341", "E-Commerce and Digital Marketing", 3, 7, 1);       // *
        add("CSC481", "Topics in Computer Science I", 3, 7, 1);           // *
        add("CSC482", "Topics in Computer Science II", 3, 8, 1);          // *

        add("MTH101", "Calculus and Analytic Geometry", 3, 1, 2);         // *
        add("PHY124", "Applied Physics", 3, 2, 2);
        add("MTH092", "Pre-Calculus II", 3, 2, 2);
        add("MTH104", "Discrete Structures", 3, 2, 2);                    // *
        add("MTH231", "Linear Algebra", 3, 3, 2);                         // *
        add("MTH242", "Ordinary Differential Equations", 3, 4, 2);        // *
        add("MTH262", "Probability and Statistics", 3, 4, 2);             // *
        add("MGT210", "Fundamentals of Marketing", 3, 6, 2);
        add("BIO310", "Introduction to Bioinformatics", 3, 7, 2);

        add("CSC102", "Introduction to ICT", 3, 1, 3);                    // *
        add("ENG101", "English Comprehension and Composition", 3, 1, 3);  // *
        add("HUM101", "Islamic Studies", 2, 1, 3);                        // *
        add("HUM120", "Expository Writing", 3, 2, 3);
        add("HUM161", "Understanding of Holy Quran - I", 1, 2, 3);
        add("HUM102", "Ideology and Constitution of Pakistan", 2, 2, 3);  // *
        add("HUM103", "Pakistan Studies", 2, 3, 3);                       // *
        add("HUM104", "Seerah of Holy Prophet S.A.W.", 2, 4, 3);          // *
        add("ENG312", "Technical and Business Writing", 3, 6, 3);         // *
        add("CSC401", "Professional Practices", 3, 7, 3);                 // *

        add("CSC490", "Field Experience / Internship", 3, 7, 4);          // *
        add("CSC497", "Capstone Project (Final Year Project) I", 3, 7, 4);  // *
        add("CSC498", "Capstone Project (Final Year Project) II", 3, 8, 4); // *
    }

    private void add(String code, String name, int credits, int semester, int category) {
        courses.add(new Course(code, name, credits, semester, category));
    }
}
