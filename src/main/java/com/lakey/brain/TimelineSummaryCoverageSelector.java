package com.lakey.brain;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class TimelineSummaryCoverageSelector {

    public SelectionResult select(
            List<TimelineSummaryCoverageEntry> coverageEntries,
            OffsetDateTime from,
            OffsetDateTime to,
            List<String> summaryPeriodTypePriority
    ) {
        if (coverageEntries == null || coverageEntries.isEmpty() || from == null || to == null || !from.isBefore(to)) {
            return new SelectionResult(List.of(), List.of());
        }

        List<Interval> remaining = new ArrayList<>();
        remaining.add(new Interval(from, to));
        List<String> priority = sanitizePriority(summaryPeriodTypePriority);

        Set<Long> selected = new LinkedHashSet<>();
        for (String periodType : priority) {
            List<TimelineSummaryCoverageEntry> entries = filterAndSort(coverageEntries, periodType, from, to);
            remaining = consumeCoverage(entries, remaining, selected);
            if (remaining.isEmpty()) {
                break;
            }
        }
        return new SelectionResult(new ArrayList<>(selected), remaining.stream()
                .map(i -> new TimeInterval(i.start, i.end))
                .toList());
    }

    private static List<String> sanitizePriority(List<String> priority) {
        if (priority == null || priority.isEmpty()) {
            return List.of("MONTHLY", "WEEKLY");
        }
        List<String> out = new ArrayList<>();
        for (String p : priority) {
            if (p == null) continue;
            String normalized = p.trim().toUpperCase();
            if (normalized.isBlank()) continue;
            if (!out.contains(normalized)) {
                out.add(normalized);
            }
        }
        return out.isEmpty() ? List.of("MONTHLY", "WEEKLY") : out;
    }

    private static List<TimelineSummaryCoverageEntry> filterAndSort(
            List<TimelineSummaryCoverageEntry> coverageEntries,
            String periodType,
            OffsetDateTime from,
            OffsetDateTime to
    ) {
        return coverageEntries.stream()
                .filter(m -> periodType.equalsIgnoreCase(m.periodType()))
                .filter(m -> overlaps(new Interval(from, to), new Interval(m.summarizedFrom(), m.summarizedTo())))
                .sorted(Comparator.comparing(TimelineSummaryCoverageEntry::summarizedFrom).thenComparing(TimelineSummaryCoverageEntry::summarizedTo))
                .toList();
    }

    private static List<Interval> consumeCoverage(
            List<TimelineSummaryCoverageEntry> candidates,
            List<Interval> remaining,
            Set<Long> selected
    ) {
        List<Interval> current = new ArrayList<>(remaining);
        for (TimelineSummaryCoverageEntry meta : candidates) {
            Interval coverage = new Interval(meta.summarizedFrom(), meta.summarizedTo());
            if (!overlapsAny(current, coverage)) {
                continue;
            }
            selected.add(meta.id());
            current = subtract(current, coverage);
            if (current.isEmpty()) {
                break;
            }
        }
        return current;
    }

    private static boolean overlapsAny(List<Interval> intervals, Interval target) {
        for (Interval i : intervals) {
            if (overlaps(i, target)) return true;
        }
        return false;
    }

    private static boolean overlaps(Interval a, Interval b) {
        return a.start.isBefore(b.end) && a.end.isAfter(b.start);
    }

    private static List<Interval> subtract(List<Interval> sources, Interval cut) {
        List<Interval> out = new ArrayList<>();
        for (Interval s : sources) {
            if (!overlaps(s, cut)) {
                out.add(s);
                continue;
            }
            if (s.start.isBefore(cut.start)) {
                out.add(new Interval(s.start, min(s.end, cut.start)));
            }
            if (s.end.isAfter(cut.end)) {
                out.add(new Interval(max(s.start, cut.end), s.end));
            }
        }
        return out.stream().filter(i -> i.start.isBefore(i.end)).toList();
    }

    private static OffsetDateTime min(OffsetDateTime a, OffsetDateTime b) {
        return a.isBefore(b) ? a : b;
    }

    private static OffsetDateTime max(OffsetDateTime a, OffsetDateTime b) {
        return a.isAfter(b) ? a : b;
    }

    private record Interval(OffsetDateTime start, OffsetDateTime end) {
    }

    public record TimelineSummaryCoverageEntry(
            Long id,
            String periodType,
            OffsetDateTime summarizedFrom,
            OffsetDateTime summarizedTo
    ) {
    }

    public record TimeInterval(
            OffsetDateTime from,
            OffsetDateTime to
    ) {
    }

    public record SelectionResult(
            List<Long> summaryIds,
            List<TimeInterval> uncoveredIntervals
    ) {
    }
}
