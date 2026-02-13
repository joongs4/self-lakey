package com.lakey.refiner.converter.devlime;

import com.lakey.model.RawEvent;
import com.lakey.model.Timeline;
import com.lakey.refiner.ConversionResult;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class DailyScrumCompletedConverter extends AbstractDevLimeConverter {

    public DailyScrumCompletedConverter() {
        super("DailyScrumCompleted");
    }

    @Override
    public ConversionResult convert(RawEvent e) {
        List<Timeline> timelines = new ArrayList<>();
        List<String> errors = new ArrayList<>();

        String teamId = req(e.payload(), "teamId", errors);
        String summary = req(e.payload(), "summary", errors);
        if (teamId != null && summary != null) {
            timelines.add(timeline(
                    e,
                    "ScrumTeam",
                    teamId,
                    "Sprint",
                    summary,
                    "DailyScrum",
                    opt(e.payload(), "dailyScrumId")
            ));
        }

        return ConversionResult.converted(timelines, List.of(), errors);
    }
}
