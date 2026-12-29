package com.placementos.service;

import com.placementos.dto.problem.CreateProblemRequest;
import com.placementos.dto.problem.ProblemResponse;
import com.placementos.dto.problem.ProblemStatsResponse;
import com.placementos.dto.problem.UpdateProblemRequest;
import com.placementos.entity.Difficulty;
import com.placementos.entity.DsaProblem;
import com.placementos.entity.ProblemStatus;
import com.placementos.entity.User;
import com.placementos.exception.ResourceNotFoundException;
import com.placementos.repository.DsaProblemRepository;
import com.placementos.repository.DsaRevisionRepository;
import com.placementos.repository.UserRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

@Service
public class DsaProblemService {

    private static final int RECENT_ACTIVITY_LIMIT = 6;

    private final DsaProblemRepository problemRepository;
    private final DsaRevisionRepository revisionRepository;
    private final UserRepository userRepository;

    public DsaProblemService(
            DsaProblemRepository problemRepository,
            DsaRevisionRepository revisionRepository,
            UserRepository userRepository
    ) {
        this.problemRepository = problemRepository;
        this.revisionRepository = revisionRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<ProblemResponse> listProblems(
            Long userId,
            Difficulty difficulty,
            String topic,
            ProblemStatus status,
            String search
    ) {
        Specification<DsaProblem> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("user").get("id"), userId));

            if (difficulty != null) {
                predicates.add(cb.equal(root.get("difficulty"), difficulty));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (topic != null && !topic.isBlank()) {
                predicates.add(cb.equal(cb.lower(root.get("topic")), topic.trim().toLowerCase(Locale.ROOT)));
            }
            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.like(cb.lower(root.get("title")), pattern));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        return problemRepository.findAll(spec, Sort.by(Sort.Direction.DESC, "updatedAt"))
                .stream()
                .map(ProblemResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProblemResponse getProblem(Long userId, Long problemId) {
        DsaProblem problem = findOwnedProblem(userId, problemId);
        return ProblemResponse.from(problem);
    }

    @Transactional
    public ProblemResponse createProblem(Long userId, CreateProblemRequest request) {
        User owner = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found"));

        LocalDate resolvedDateSolved = resolveDateSolved(request.status(), request.dateSolved());

        DsaProblem problem = new DsaProblem(
                owner,
                request.title(),
                normalizeOptional(request.problemUrl()),
                request.difficulty(),
                request.topic(),
                request.status(),
                normalizeOptional(request.notes()),
                resolvedDateSolved
        );

        DsaProblem saved = problemRepository.save(problem);
        return ProblemResponse.from(saved);
    }

    @Transactional
    public ProblemResponse updateProblem(Long userId, Long problemId, UpdateProblemRequest request) {
        DsaProblem problem = findOwnedProblem(userId, problemId);

        problem.setTitle(request.title());
        problem.setProblemUrl(normalizeOptional(request.problemUrl()));
        problem.setDifficulty(request.difficulty());
        problem.setTopic(request.topic());
        problem.setStatus(request.status());
        problem.setNotes(normalizeOptional(request.notes()));
        problem.setDateSolved(resolveDateSolved(request.status(), request.dateSolved()));

        DsaProblem saved = problemRepository.save(problem);
        return ProblemResponse.from(saved);
    }

    @Transactional
    public void deleteProblem(Long userId, Long problemId) {
        DsaProblem problem = findOwnedProblem(userId, problemId);
        // Clean child revision records explicitly before deleting the parent problem
        revisionRepository.deleteAllByProblemIdAndUserId(problemId, userId);
        problemRepository.delete(problem);
    }

    @Transactional(readOnly = true)
    public ProblemStatsResponse getStats(Long userId) {
        List<DsaProblem> problems = problemRepository.findAllByUserIdOrderByUpdatedAtDesc(userId);

        long totalProblems = problems.size();
        long totalSolved = 0;
        long attempted = 0;
        long notStarted = 0;

        Map<Difficulty, long[]> diffCounts = new EnumMap<>(Difficulty.class);
        for (Difficulty d : Difficulty.values()) {
            diffCounts.put(d, new long[2]); // [total, solved]
        }

        // Case-insensitive topic grouping keeping first-seen display casing
        Map<String, TopicAccumulator> topicMap = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);

        for (DsaProblem p : problems) {
            long[] bucket = diffCounts.get(p.getDifficulty());
            bucket[0]++;

            TopicAccumulator acc = topicMap.computeIfAbsent(
                    p.getTopic(),
                    key -> new TopicAccumulator(p.getTopic())
            );
            acc.total++;

            switch (p.getStatus()) {
                case SOLVED -> {
                    totalSolved++;
                    bucket[1]++;
                    acc.solved++;
                }
                case ATTEMPTED -> {
                    attempted++;
                    acc.attempted++;
                }
                case NOT_STARTED -> notStarted++;
            }
        }

        List<ProblemStatsResponse.DifficultyBucket> difficultyDistribution = List.of(
                new ProblemStatsResponse.DifficultyBucket(Difficulty.EASY, diffCounts.get(Difficulty.EASY)[0], diffCounts.get(Difficulty.EASY)[1]),
                new ProblemStatsResponse.DifficultyBucket(Difficulty.MEDIUM, diffCounts.get(Difficulty.MEDIUM)[0], diffCounts.get(Difficulty.MEDIUM)[1]),
                new ProblemStatsResponse.DifficultyBucket(Difficulty.HARD, diffCounts.get(Difficulty.HARD)[0], diffCounts.get(Difficulty.HARD)[1])
        );

        List<ProblemStatsResponse.TopicProgress> topicProgress = topicMap.values().stream()
                .map(acc -> new ProblemStatsResponse.TopicProgress(acc.displayName, acc.total, acc.solved, acc.attempted))
                .sorted(Comparator.comparingLong(ProblemStatsResponse.TopicProgress::total).reversed()
                        .thenComparing(ProblemStatsResponse.TopicProgress::topic, String.CASE_INSENSITIVE_ORDER))
                .toList();

        List<String> availableTopics = topicMap.values().stream()
                .map(acc -> acc.displayName)
                .toList();

        List<ProblemStatsResponse.RecentActivityItem> recentActivity = problems.stream()
                .limit(RECENT_ACTIVITY_LIMIT)
                .map(p -> new ProblemStatsResponse.RecentActivityItem(
                        p.getId(),
                        p.getTitle(),
                        p.getTopic(),
                        p.getDifficulty(),
                        p.getStatus(),
                        p.getDateSolved(),
                        p.getUpdatedAt()
                ))
                .toList();

        return new ProblemStatsResponse(
                totalProblems,
                totalSolved,
                diffCounts.get(Difficulty.EASY)[1],
                diffCounts.get(Difficulty.MEDIUM)[1],
                diffCounts.get(Difficulty.HARD)[1],
                attempted,
                notStarted,
                difficultyDistribution,
                topicProgress,
                recentActivity,
                availableTopics
        );
    }

    private DsaProblem findOwnedProblem(Long userId, Long problemId) {
        // Returns 404 both when missing and when owned by another user to avoid leaking existence
        return problemRepository.findByIdAndUserId(problemId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Problem not found"));
    }

    private LocalDate resolveDateSolved(ProblemStatus status, LocalDate requestedDate) {
        if (status == ProblemStatus.SOLVED) {
            return requestedDate != null ? requestedDate : LocalDate.now(ZoneOffset.UTC);
        }
        return null;
    }

    private String normalizeOptional(String raw) {
        if (raw == null) return null;
        String trimmed = raw.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static final class TopicAccumulator {
        final String displayName;
        long total;
        long solved;
        long attempted;

        TopicAccumulator(String displayName) {
            this.displayName = displayName;
        }
    }
}
