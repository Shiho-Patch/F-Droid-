package de.storchp.fdroidbuildstatus.adapter.fdroid;

import static java.util.stream.Collectors.toList;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.annotations.JsonAdapter;

import java.lang.reflect.Type;
import java.util.HashSet;
import java.util.Set;

@JsonAdapter(FailedBuilds.Deserializer.class)
public class FailedBuilds {

    private final Set<FailedBuildItem> failedBuildItems = new HashSet<>();

    public Set<FailedBuildItem> getFailedBuildItems() {
        return failedBuildItems;
    }

    public static class Deserializer implements JsonDeserializer<FailedBuilds> {

        @Override
        public FailedBuilds deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) {
            try {
                var failedBuilds = new FailedBuilds();
                if (json.isJsonArray()) {
                    var array = json.getAsJsonArray();
                    for (int i = 0; i < array.size(); i++) {
                        var element = array.get(i);
                        if (element.isJsonArray()) {
                            var item = new FailedBuildItem();
                            var elements = element.getAsJsonArray();
                            item.setId(elements.get(0).getAsString());
                            item.setCurrentVersionCode(elements.get(1).getAsString());
                            failedBuilds.failedBuildItems.add(item);
                        }
                    }
                } else if (json.isJsonObject()) {
                    var object = json.getAsJsonObject();
                    failedBuilds.failedBuildItems.addAll(object.entrySet().stream()
                            .map(e -> {
                                var item = new FailedBuildItem();
                                item.setId(e.getKey());
                                var element = e.getValue();
                                if (element.isJsonArray()) {
                                    item.setCurrentVersionCode(element.getAsJsonArray().get(0).getAsString());
                                }
                                return item;
                            })
                            .collect(toList()));
                }
                return failedBuilds;
            } catch (Exception e) {
                return null;
            }
        }
    }

}
