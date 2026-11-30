package com.example.backend_service.domain;

import jakarta.persistence.*;

@Entity
@Table(
        name = "contest_problems",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_cp_contest_problem", columnNames = {"contest_id", "problem_id"}),
                @UniqueConstraint(name = "uq_cp_contest_label", columnNames = {"contest_id", "problem_label"})
        }
)
public class ContestProblem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "contest_problem_id")
    private Long contestProblemId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "contest_id", nullable = false)
    private Contest contest;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "problem_id", nullable = false)
    private Problem problem;

    @Column(name = "problem_label", length = 10, nullable = false)
    private String problemLabel;

    @Column(name = "order_index", nullable = false)
    private int orderIndex = 1;

    public ContestProblem() {
    }

    public ContestProblem(Contest contest, Problem problem, String problemLabel, int orderIndex) {
        this.contest = contest;
        this.problem = problem;
        this.problemLabel = problemLabel;
        this.orderIndex = orderIndex;
    }

    public Long getContestProblemId() {
        return contestProblemId;
    }

    public Contest getContest() {
        return contest;
    }

    public void setContest(Contest contest) {
        this.contest = contest;
    }

    public Problem getProblem() {
        return problem;
    }

    public void setProblem(Problem problem) {
        this.problem = problem;
    }

    public String getProblemLabel() {
        return problemLabel;
    }

    public void setProblemLabel(String problemLabel) {
        this.problemLabel = problemLabel;
    }

    public int getOrderIndex() {
        return orderIndex;
    }

    public void setOrderIndex(int orderIndex) {
        this.orderIndex = orderIndex;
    }
}
