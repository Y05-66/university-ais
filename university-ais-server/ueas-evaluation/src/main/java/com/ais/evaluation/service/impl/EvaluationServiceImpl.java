package com.ais.evaluation.service.impl;

import com.ais.basic.entity.Course;
import com.ais.basic.entity.CourseOffer;
import com.ais.basic.mapper.CourseMapper;
import com.ais.basic.mapper.CourseOfferMapper;
import com.ais.basic.mapper.TeacherMapper;
import com.ais.common.result.PageResult;
import com.ais.evaluation.entity.EvaluationQuestionnaire;
import com.ais.evaluation.entity.EvaluationResult;
import com.ais.evaluation.mapper.EvaluationQuestionnaireMapper;
import com.ais.evaluation.mapper.EvaluationResultMapper;
import com.ais.evaluation.service.EvaluationService;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 教学评价服务实现类。
 *
 * <p>提供评价问卷的分页查询和学生评价提交功能。
 */
@Service
@RequiredArgsConstructor
public class EvaluationServiceImpl extends ServiceImpl<EvaluationQuestionnaireMapper, EvaluationQuestionnaire> implements EvaluationService {

    private final EvaluationResultMapper resultMapper;
    private final TeacherMapper teacherMapper;
    private final CourseOfferMapper courseOfferMapper;
    private final CourseMapper courseMapper;

    @Override
    public PageResult<EvaluationQuestionnaire> pageQuery(Map<String, Object> params, long current, long size) {
        IPage<EvaluationQuestionnaire> page = baseMapper.selectPage(new Page<>(current, size), buildWrapper(params));
        fillTeacherCourseNames(page.getRecords());
        return PageResult.of(page);
    }

    /**
     * 批量填充问卷中的教师姓名与课程名称，避免 N+1 查询。
     */
    private void fillTeacherCourseNames(List<EvaluationQuestionnaire> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        Set<Long> teacherIds = records.stream()
                .map(EvaluationQuestionnaire::getTeacherId)
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toSet());
        Set<Long> offerIds = records.stream()
                .map(EvaluationQuestionnaire::getCourseOfferId)
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toSet());

        Map<Long, String> teacherNames = new HashMap<>();
        if (!teacherIds.isEmpty()) {
            teacherMapper.selectBatchIds(new ArrayList<>(teacherIds))
                    .forEach(t -> teacherNames.put(t.getId(), t.getName()));
        }

        // course_offer.id -> course.name 映射
        Map<Long, String> courseNames = new HashMap<>();
        if (!offerIds.isEmpty()) {
            for (CourseOffer offer : courseOfferMapper.selectBatchIds(new ArrayList<>(offerIds))) {
                if (offer.getCourseId() != null) {
                    courseNames.computeIfAbsent(offer.getId(), k -> courseName(offer.getCourseId()));
                }
            }
        }

        for (EvaluationQuestionnaire q : records) {
            if (q.getTeacherId() != null) {
                q.setTeacherName(teacherNames.get(q.getTeacherId()));
            }
            if (q.getCourseOfferId() != null) {
                q.setCourseName(courseNames.get(q.getCourseOfferId()));
            }
        }
    }

    private String courseName(Long courseId) {
        Course course = courseMapper.selectById(courseId);
        return course != null ? course.getName() : null;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submitEvaluation(Long questionnaireId, Long studentId, Integer score, String comment) {
        EvaluationResult result = new EvaluationResult();
        result.setQuestionnaireId(questionnaireId);
        result.setStudentId(studentId);
        result.setScore(score);
        result.setComment(comment);
        resultMapper.insert(result);
    }

    private com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<EvaluationQuestionnaire> buildWrapper(Map<String, Object> params) {
        com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<EvaluationQuestionnaire> w =
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<>();
        w.eq(params.get("teacherId") != null, EvaluationQuestionnaire::getTeacherId, params.get("teacherId"));
        w.eq(params.get("courseOfferId") != null, EvaluationQuestionnaire::getCourseOfferId, params.get("courseOfferId"));
        w.orderByDesc(EvaluationQuestionnaire::getId);
        return w;
    }
}