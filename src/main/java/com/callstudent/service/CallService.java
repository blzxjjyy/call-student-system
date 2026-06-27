package com.callstudent.service;

import com.callstudent.model.Student;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.util.*;

@Service
public class CallService {
    private static final String DATA_FILE = "students.json";//定义文件名称
    private final ObjectMapper objectMapper;//映射
    private List<Student> students;
    private int idCounter = 1;
    private Student currentStudent = null;
    private List<String> history = new ArrayList<>();//定义点名记录链表
    private int noAnswerCount = 0;//定义连续未回答正确次数，便于转换策略
    private int threshold = 3;

    public CallService() {
        this.objectMapper = new ObjectMapper();
        this.objectMapper.enable(SerializationFeature.INDENT_OUTPUT);
        loadFromFile();
    }
    private void loadFromFile() {
        File file = new File(DATA_FILE);
        if (!file.exists()) {
            this.students = new ArrayList<>();
            this.idCounter = 1;
            this.history = new ArrayList<>();
            this.noAnswerCount = 0;
            this.currentStudent = null;
            return;
        }
        try {
            Map<String, Object> data = objectMapper.readValue(file,
                    new TypeReference<Map<String, Object>>() {});
            List<Map<String, Object>> studentMaps = (List<Map<String, Object>>) data.get("students");//解析学生列表
            this.students = new ArrayList<>();
            int maxIdNum = 0;
            for (Map<String, Object> map : studentMaps) {
                String id = (String) map.get("id");
                String name = (String) map.get("name");
                int callCount = (int) map.get("callCount");
                int answerCount = (int) map.get("answerCount");
                Student s = new Student(id, name);
                s.setCallCount(callCount);
                s.setAnswerCount(answerCount);
                students.add(s);
                String numPart = id.substring(1);//提取学号数字部分，便于恢复idCounter
                try {
                    int num = Integer.parseInt(numPart);
                    if (num > maxIdNum) {
                        maxIdNum = num;
                    }
                } catch (NumberFormatException ignored) {}
            }
            this.idCounter = maxIdNum + 1;//防止学号重复
            List<String> historyList = (List<String>) data.get("history");//解析历史记录
            this.history = historyList != null ? new ArrayList<>(historyList) : new ArrayList<>();
            Integer noAnswer = (Integer) data.get("noAnswerCount");//解析连续未回答次数
            this.noAnswerCount = noAnswer != null ? noAnswer : 0;
            Integer th = (Integer) data.get("threshold");
            this.threshold = th != null ? th : 3;
            this.currentStudent = null;
        } catch (Exception e) {
            System.err.println("读取数据文件失败，使用空数据：" + e.getMessage());
            this.students = new ArrayList<>();
            this.idCounter = 1;
            this.history = new ArrayList<>();
            this.noAnswerCount = 0;
            this.threshold = 3;
            this.currentStudent = null;
        }
    }
    private void saveToFile() {
        try {
            Map<String, Object> data = new LinkedHashMap<>();
            List<Map<String, Object>> studentMaps = new ArrayList<>();//建立学生数据列表
            for (Student s : students) {
                Map<String, Object> map = new LinkedHashMap<>();
                map.put("id", s.getId());
                map.put("name", s.getName());
                map.put("callCount", s.getCallCount());
                map.put("answerCount", s.getAnswerCount());
                studentMaps.add(map);
            }
            data.put("students", studentMaps);
            data.put("history", history);
            data.put("noAnswerCount", noAnswerCount);
            data.put("threshold", threshold);
            objectMapper.writeValue(new File(DATA_FILE), data);
        } catch (IOException e) {
            System.err.println("保存数据文件失败：" + e.getMessage());
            e.printStackTrace();
        }
    }
    //学生管理
    public Student addStudent(String name) {//只添加姓名，学号自动生成
        if (name == null || name.trim().isEmpty()) {
            return null;
        }
        String id = "S" + String.format("%04d", idCounter++);
        Student s = new Student(id, name.trim());
        students.add(s);
        saveToFile();
        return s;
    }
    public Student addStudent(String id, String name) {//添加学号和姓名
        if (name == null || name.trim().isEmpty()) {
            return null;
        }
        Student s = new Student(id, name.trim());
        students.add(s);
        saveToFile();
        return s;
    }
    public int addStudents(String names) {//批量导入学生
        if (names == null || names.trim().isEmpty()) {
            return 0;
        }
        String[] parts = names.split("\\R");
        int count = 0;
        for (String part : parts) {
            String line = part.trim();
            if (line.isEmpty()) continue;
            // 格式:"学号 姓名"或"姓名"
            String[] tokens = line.split("[\\s　]+", 2);
            if (tokens.length == 2 && !tokens[1].isEmpty()) {
                addStudent(tokens[0], tokens[1]);
                count++;
            } else {
                addStudent(line);
                count++;
            }
        }
        saveToFile();
        return count;
    }
    public boolean deleteStudent(String id) {//按学号删除学生
        for (int i = 0; i < students.size(); i++) {
            if (students.get(i).getId().equals(id)) {
                students.remove(i);
                saveToFile();
                return true;
            }
        }
        return false;
    }
    public boolean deleteStudentByName(String name) {//按姓名删除学生
        for (int i = 0; i < students.size(); i++) {
            if (students.get(i).getName().equals(name)) {
                students.remove(i);
                saveToFile();
                return true;
            }
        }
        return false;
    }
    public void clearAllStudents() {//清空所有学生数据
        students.clear();
        history.clear();
        currentStudent = null;
        noAnswerCount = 0;
        idCounter = 1;
        saveToFile();
    }
    public List<Student> getAllStudents() {
        return students;
    }
    public int getStudentCount() {
        return students.size();
    }
    //点名功能
    public Student call() {
        if (students.isEmpty()) {
            return null;
        }
        Student selected;
        if (noAnswerCount >= threshold) {
            selected = pickByHighAnswerRate();
        } else {
            selected = pickByLowCallCount();
        }
        if (selected == null) {
            selected = students.get(0);
        }
        selected.addCallCount();
        currentStudent = selected;
        saveToFile();
        return selected;
    }
    private Student pickByLowCallCount() {
        Student target = students.get(0);
        int minCount = target.getCallCount();
        for (Student s : students) {
            if (s.getCallCount() < minCount) {
                minCount = s.getCallCount();
                target = s;
            }
        }
        return target;
    }
    private Student pickByHighAnswerRate() {
        Student target = students.get(0);
        double maxRate = target.getAnswerRate();
        for (Student s : students) {
            if (s.getAnswerRate() > maxRate) {
                maxRate = s.getAnswerRate();
                target = s;
            }
        }
        return target;
    }
    public void markAnswer(boolean answered) {
        if (currentStudent == null) {
            return;
        }
        String record = currentStudent.getName();
        if (answered) {
            currentStudent.addAnswerCount();
            noAnswerCount = 0;
            record += " 回答正确";
        } else {
            noAnswerCount++;
            record += " 未回答";
        }
        history.add(record);
        if (history.size() > 50) {
            history.remove(0);
        }
        currentStudent = null;
        saveToFile();
    }
    public void markWrong() {
        if (currentStudent == null) {
            return;
        }
        noAnswerCount++;
        String record = currentStudent.getName() + " 回答错误";
        history.add(record);
        if (history.size() > 50) {
            history.remove(0);
        }
        currentStudent = null;
        saveToFile();
    }
    public Student getCurrentStudent() {
        return currentStudent;
    }
    public List<String> getHistory() {
        return history;
    }
    public int getNoAnswerCount() {
        return noAnswerCount;
    }
    public int getThreshold() {
        return threshold;
    }
    public void setThreshold(int threshold) {
        this.threshold = threshold < 1 ? 1 : threshold;
        saveToFile();
    }
    //统计与重置
    public void resetAllStats() {
        for (Student s : students) {
            s.reset();
        }
        history.clear();
        currentStudent = null;
        noAnswerCount = 0;
        saveToFile();
    }
    public void resetNoAnswerCount() {
        noAnswerCount = 0;
        saveToFile();
    }
    public int getTotalCallCount() {
        int total = 0;
        for (Student s : students) {
            total += s.getCallCount();
        }
        return total;
    }
    public int getTotalAnswerCount() {
        int total = 0;
        for (Student s : students) {
            total += s.getAnswerCount();
        }
        return total;
    }
    public double getOverallRate() {
        int totalCalls = getTotalCallCount();
        if (totalCalls == 0) return 0.0;
        return (double) getTotalAnswerCount() / totalCalls * 100;
    }
    public List<Student> sortByCallCountDesc() {
        List<Student> sorted = new ArrayList<>(students);
        for (int i = 0; i < sorted.size() - 1; i++) {
            for (int j = 0; j < sorted.size() - 1 - i; j++) {
                if (sorted.get(j).getCallCount() < sorted.get(j + 1).getCallCount()) {
                    Student temp = sorted.get(j);
                    sorted.set(j, sorted.get(j + 1));
                    sorted.set(j + 1, temp);
                }
            }
        }
        return sorted;
    }
    public List<Student> sortByRateDesc() {
        List<Student> sorted = new ArrayList<>(students);
        for (int i = 0; i < sorted.size() - 1; i++) {
            for (int j = 0; j < sorted.size() - 1 - i; j++) {
                if (sorted.get(j).getAnswerRate() < sorted.get(j + 1).getAnswerRate()) {
                    Student temp = sorted.get(j);
                    sorted.set(j, sorted.get(j + 1));
                    sorted.set(j + 1, temp);
                }
            }
        }
        return sorted;
    }
}