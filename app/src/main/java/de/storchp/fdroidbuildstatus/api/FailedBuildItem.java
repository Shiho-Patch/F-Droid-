package de.storchp.fdroidbuildstatus.api;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.annotations.JsonAdapter;

import java.lang.reflect.Type;

import de.storchp.fdroidbuildstatus.model.BuildStatus;

@JsonAdapter(FailedBuildItem.Deserializer.class)
public class FailedBuildItem extends BuildItem {

    public FailedBuildItem() {
        super();
        setStatus(BuildStatus.FAILED);
    }

    public static class Deserializer implements JsonDeserializer<FailedBuildItem> {

        @Override
        public FailedBuildItem deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) {
            try {
                FailedBuildItem item = new FailedBuildItem();
                if (json.isJsonArray()) {
                    var elements = json.getAsJsonArray();
                    item.setId(elements.get(0).getAsString());
                    item.setCurrentVersionCode(elements.get(1).getAsString());
                }
                return item;
            } catch (Exception e) {
                return null;
            }
        }
    }

}
