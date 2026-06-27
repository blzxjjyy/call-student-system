package com.callstudent.controller;

import com.callstudent.model.Student;
import com.callstudent.service.CallService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.*;

@Controller
public class CallController {
    @Autowired
    private CallService callService;
    @GetMapping("/")
    public String index(Model model) {
        model.addAttribute("students", callService.getAllStudents());
        model.addAttribute("currentStudent", callService.getCurrentStudent());
        model.addAttribute("history", callService.getHistory());
        model.addAttribute("noAnswerCount", callService.getNoAnswerCount());
        model.addAttribute("threshold", callService.getThreshold());
        model.addAttribute("totalCalls", callService.getTotalCallCount());
        model.addAttribute("totalAnswers", callService.getTotalAnswerCount());
        model.addAttribute("overallRate", String.format("%.1f", callService.getOverallRate()));
        model.addAttribute("sortedByCalls", callService.sortByCallCountDesc());
        model.addAttribute("sortedByRate", callService.sortByRateDesc());
        return "index";
    }
    @PostMapping("/students/batch")
    public String addStudents(@RequestParam String names, RedirectAttributes redirect) {
        if (names == null || names.trim().isEmpty()) {
            redirect.addFlashAttribute("error", "请输入学生姓名");
            return "redirect:/";
        }
        int count = callService.addStudents(names);
        redirect.addFlashAttribute("message", "成功导入 " + count + " 名学生");
        return "redirect:/";
    }
    @GetMapping("/students/delete/{id}")
    public String deleteStudent(@PathVariable String id, RedirectAttributes redirect) {
        if (callService.deleteStudent(id)) {
            redirect.addFlashAttribute("message", "已删除学生：" + id);
        } else {
            redirect.addFlashAttribute("error", "未找到该学生");
        }
        return "redirect:/";
    }
    @GetMapping("/call")
    public String call(RedirectAttributes redirect) {
        if (callService.getStudentCount() == 0) {
            redirect.addFlashAttribute("error", "请先导入学生名单");
            return "redirect:/";
        }
        Student called = callService.call();
        if (called != null) {
            redirect.addFlashAttribute("message", "点到：" + called.getName() + "（" + called.getId() + "）");
        }
        return "redirect:/";
    }
    @GetMapping("/answer/yes")
    public String answerYes(RedirectAttributes redirect) {
        if (callService.getCurrentStudent() == null) {
            redirect.addFlashAttribute("error", "请先点名");
            return "redirect:/";
        }
        String name = callService.getCurrentStudent().getName();
        callService.markAnswer(true);
        redirect.addFlashAttribute("message", name + " 回答正确！");
        return "redirect:/";
    }
    @GetMapping("/answer/no")
    public String answerNo(RedirectAttributes redirect) {
        if (callService.getCurrentStudent() == null) {
            redirect.addFlashAttribute("error", "请先点名");
            return "redirect:/";
        }
        String name = callService.getCurrentStudent().getName();
        callService.markAnswer(false);
        redirect.addFlashAttribute("warning", name + " 未回答（连续未回答：" + callService.getNoAnswerCount() + "次）");
        return "redirect:/";
    }
    @GetMapping("/answer/wrong")
    public String answerWrong(RedirectAttributes redirect) {
        if (callService.getCurrentStudent() == null) {
            redirect.addFlashAttribute("error", "请先点名");
            return "redirect:/";
        }
        String name = callService.getCurrentStudent().getName();
        callService.markWrong();
        redirect.addFlashAttribute("warning", name + " 回答错误（连续未回答：" + callService.getNoAnswerCount() + "次）");
        return "redirect:/";
    }
    @PostMapping("/threshold")
    public String setThreshold(@RequestParam int threshold, RedirectAttributes redirect) {
        callService.setThreshold(threshold);
        redirect.addFlashAttribute("message", "阈值已设置为 " + threshold);
        return "redirect:/";
    }
    @GetMapping("/reset")
    public String resetStats(RedirectAttributes redirect) {
        callService.resetAllStats();
        redirect.addFlashAttribute("message", "所有统计数据已重置");
        return "redirect:/";
    }
    @GetMapping("/clear")
    public String clearAll(RedirectAttributes redirect) {
        callService.clearAllStudents();
        redirect.addFlashAttribute("message", "所有学生已清空");
        return "redirect:/";
    }
}