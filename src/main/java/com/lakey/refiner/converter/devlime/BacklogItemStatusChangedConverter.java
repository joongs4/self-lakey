package com.lakey.refiner.converter.devlime;

import com.lakey.model.RawEvent;
import com.lakey.model.Timeline;
import com.lakey.refiner.ConversionResult;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class BacklogItemStatusChangedConverter extends AbstractDevLimeConverter {

    public BacklogItemStatusChangedConverter() {
        super("BacklogItemStatusChanged");
    }

    @Override
    public ConversionResult convert(RawEvent e) {
        List<Timeline> timelines = new ArrayList<>();
        List<String> errors = new ArrayList<>();

        String assigneeId = req(e.payload(), "assigneeId", errors);
        String backlogItemId = req(e.payload(), "backlogItemId", errors);
        String toStatus = req(e.payload(), "toStatus", errors);
        if (assigneeId != null && backlogItemId != null && toStatus != null) {
            timelines.add(timeline(
                    e,
                    "Member",
                    assigneeId,
                    "Work",
                    "담당 작업 %s 상태가 %s로 변경되었습니다.".formatted(backlogItemId, toStatus),
                    "BacklogItem",
                    backlogItemId
            ));
        }

        return ConversionResult.converted(timelines, List.of(), errors);
    }
}
