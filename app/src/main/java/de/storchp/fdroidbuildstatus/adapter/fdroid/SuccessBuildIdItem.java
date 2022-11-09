package de.storchp.fdroidbuildstatus.adapter.fdroid;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.annotations.JsonAdapter;

import java.lang.reflect.Type;

import de.storchp.fdroidbuildstatus.model.BuildStatus;

@JsonAdapter(SuccessBuildIdItem.Deserializer.class)
public class SuccessBuildIdItem extends BuildItem {

    public SuccessBuildIdItem(String id, String versionCode) {
        super(id, versionCode, BuildStatus.SUCCESS);
    }

    public static class Deserializer implements JsonDeserializer<SuccessBuildIdItem> {

        @Override
        public SuccessBuildIdItem deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) {
            try {
                if (json.isJsonArray() && json.getAsJsonArray().size() > 1) {
                    var elements = json.getAsJsonArray();
                    return new SuccessBuildIdItem(elements.get(0).getAsString(), elements.get(1).getAsString());
                }
                return null;
            } catch (Exception e) {
                return null;
            }
        }
    }

}
