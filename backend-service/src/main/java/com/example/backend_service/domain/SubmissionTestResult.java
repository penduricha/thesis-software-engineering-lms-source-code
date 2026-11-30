package com.example.backend_service.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "submission_test_results")
public class SubmissionTestResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "result_id")
    private Long resultId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "submission_id", nullable = false)
    private Submission submission;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "test_case_id", nullable = false)
    private TestCase testCase;

    @Column(name = "order_index", nullable = false)
    private int orderIndex;

    @Enumerated(EnumType.STRING)
    @Column(name = "verdict", length = 20, nullable = false)
    private Verdict verdict;

    @Column(name = "execution_time_ms", nullable = false)
    private int executionTimeMs = 0;

    @Column(name = "actual_output_preview", columnDefinition = "TEXT")
    private String actualOutputPreview;

    public SubmissionTestResult() {
    }

    public SubmissionTestResult(Submission submission, TestCase testCase, int orderIndex, Verdict verdict, int executionTimeMs, String actualOutputPreview) {
        this.submission = submission;
        this.testCase = testCase;
        this.orderIndex = orderIndex;
        this.verdict = verdict;
        this.executionTimeMs = executionTimeMs;
        this.actualOutputPreview = actualOutputPreview;
    }

    public Long getResultId() {
        return resultId;
    }

    public Submission getSubmission() {
        return submission;
    }

    public TestCase getTestCase() {
        return testCase;
    }

    public int getOrderIndex() {
        return orderIndex;
    }

    public Verdict getVerdict() {
        return verdict;
    }

    public int getExecutionTimeMs() {
        return executionTimeMs;
    }

    public String getActualOutputPreview() {
        return actualOutputPreview;
    }
}
