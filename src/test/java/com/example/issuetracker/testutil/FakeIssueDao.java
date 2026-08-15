package com.example.issuetracker.testutil;

import com.example.issuetracker.dao.IssueDao;
import com.example.issuetracker.exception.DataAccessException;
import com.example.issuetracker.model.Issue;
import com.example.issuetracker.model.IssueStatus;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

/** Simple in-memory {@link IssueDao} fake for service-layer unit tests. */
public class FakeIssueDao implements IssueDao {

    private final Map<Long, Issue> issues = new LinkedHashMap<>();
    private final AtomicLong nextId = new AtomicLong(1);

    @Override
    public Issue create(Issue issue) {
        long id = nextId.getAndIncrement();
        issue.setId(id);
        issues.put(id, issue);
        return issue;
    }

    @Override
    public Optional<Issue> findById(Long id) {
        return Optional.ofNullable(issues.get(id));
    }

    @Override
    public List<Issue> findAll() {
        return new ArrayList<>(issues.values());
    }

    @Override
    public List<Issue> findByStatus(IssueStatus status) {
        List<Issue> result = new ArrayList<>();
        for (Issue issue : issues.values()) {
            if (issue.getStatus() == status) {
                result.add(issue);
            }
        }
        return result;
    }

    @Override
    public void update(Issue issue) {
        if (!issues.containsKey(issue.getId())) {
            throw new DataAccessException("No issue id=" + issue.getId(), null);
        }
        issues.put(issue.getId(), issue);
    }
}
