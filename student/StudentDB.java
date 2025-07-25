package info.kgeorgiy.ja.dolia.student;

import info.kgeorgiy.java.advanced.student.GroupName;
import info.kgeorgiy.java.advanced.student.Student;
import info.kgeorgiy.java.advanced.student.StudentQuery;

import java.util.*;
import java.util.function.BinaryOperator;
import java.util.function.Function;
import java.util.stream.Collector;
import java.util.stream.Collectors;

public class StudentDB implements StudentQuery {
    private final static Comparator<Student> STUDENT_COMPARATOR =
            Comparator
                    .comparing(Student::firstName)
                    .thenComparing(Student::lastName)
                    .thenComparing(Student::id);

    private <T, R> R get(List<Student> students, Function<Student, T> function, Collector<T, ?, R> collector) {
        return students.stream().map(function).collect(collector);
    }

    @Override
    public List<String> getFirstNames(List<Student> students) {
        return get(students, Student::firstName, Collectors.toList());
    }

    @Override
    public List<String> getLastNames(List<Student> students) {
        return get(students, Student::lastName, Collectors.toList());
    }

    @Override
    public List<GroupName> getGroupNames(List<Student> students) {
        return get(students, Student::groupName, Collectors.toList());
    }

    @Override
    public List<String> getFullNames(List<Student> students) {
        return get(students, student -> student.firstName() + " " + student.lastName(), Collectors.toList());
    }

    @Override
    public Set<String> getDistinctFirstNames(List<Student> students) {
        return get(students, Student::firstName, Collectors.toCollection(TreeSet::new));
    }
   public String getMaxStudentFirstName(List<Student> students) {
        return students.stream().max(Student::compareTo).map(Student::firstName).orElse("");
    }

    private List<Student> sortStudents(Collection<Student> students, Comparator<Student> comparator) {
        return students.stream().sorted(comparator).toList();
    }

    @Override
    public List<Student> sortStudentsById(Collection<Student> students) {
        return sortStudents(students, Student::compareTo);
    }

    @Override
    public List<Student> sortStudentsByName(Collection<Student> students) {
        return sortStudents(students, STUDENT_COMPARATOR);
    }

    private <T, R> R findStudents(Collection<Student> students, Function<Student, T> function, T parameter,
                                  Collector<Student, ?, R> collector) {
        return students.stream().filter(student -> function.apply(student).equals(parameter))
                .sorted(STUDENT_COMPARATOR).collect(collector);
    }

    @Override
    public List<Student> findStudentsByFirstName(Collection<Student> students, String name) {
        return findStudents(students, Student::firstName, name, Collectors.toList());
    }

    @Override
    public List<Student> findStudentsByLastName(Collection<Student> students, String name) {
        return findStudents(students, Student::lastName, name, Collectors.toList());
    }

    @Override
    public List<Student> findStudentsByGroup(Collection<Student> students, GroupName group) {
        return findStudents(students, Student::groupName, group, Collectors.toList());
    }

    @Override
    public Map<String, String> findStudentNamesByGroup(Collection<Student> students, GroupName group) {
        return findStudents(students, Student::groupName, group,
                Collectors.toMap(Student::lastName, Student::firstName, BinaryOperator.minBy(String::compareTo)));
    }
}
