package com.example.backend_service.domain;

import jakarta.persistence.*;

@Entity
@Table(
        name = "test_cases",
        indexes = @Index(name = "idx_test_cases_problem_order", columnList = "problem_id, order_index")
)
public class TestCase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "test_case_id")
    private Long testCaseId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "problem_id", nullable = false)
    private Problem problem;

    @Column(name = "order_index", nullable = false)
    private int orderIndex = 1;

    @Column(name = "stdin_data", columnDefinition = "LONGTEXT", nullable = false)
    private String stdinData;

    @Column(name = "expected_output", columnDefinition = "LONGTEXT", nullable = false)
    private String expectedOutput;

    @Column(name = "is_sample", nullable = false)
    private boolean sample = false;

    @Column(name = "explanation", columnDefinition = "TEXT")
    private String explanation;

    public TestCase() {
    }

    public TestCase(int orderIndex, String stdinData, String expectedOutput, boolean sample, String explanation) {
        this.orderIndex = orderIndex;
        this.stdinData = stdinData;
        this.expectedOutput = expectedOutput;
        this.sample = sample;
        this.explanation = explanation;
    }

    public Long getTestCaseId() {
        return testCaseId;
    }

    public void setTestCaseId(Long testCaseId) {
        this.testCaseId = testCaseId;
    }

    public Problem getProblem() {
        return problem;
    }

    public void setProblem(Problem problem) {
        this.problem = problem;
    }

    public int getOrderIndex() {
        return orderIndex;
    }

    public void setOrderIndex(int orderIndex) {
        this.orderIndex = orderIndex;
    }

    public String getStdinData() {
        return stdinData;
    }

    public void setStdinData(String stdinData) {
        this.stdinData = stdinData;
    }

    public String getExpectedOutput() {
        return expectedOutput;
    }

    public void setExpectedOutput(String expectedOutput) {
        this.expectedOutput = expectedOutput;
    }

    public boolean isSample() {
        return sample;
    }

    public void setSample(boolean sample) {
        this.sample = sample;
    }

    public String getExplanation() {
        return explanation;
    }

    public void setExplanation(String explanation) {
        this.explanation = explanation;
    }
}
