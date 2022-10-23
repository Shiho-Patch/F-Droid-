package de.storchp.fdroidbuildstatus.adapter.fdroid;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.annotations.JsonAdapter;

import java.lang.reflect.Type;

import de.storchp.fdroidbuildstatus.model.BuildStatus;

@JsonAdapter(SuccessBuildIdItem.Deserializer.class)
public class SuccessBuildIdItem extends BuildItem {

    public SuccessBuildIdItem() {
        super();
        setStatus(BuildStatus.SUCCESS);
    }

    public SuccessBuildIdItem(String id, String currentVersionCode) {
        this();
        setId(id);
        setCurrentVersionCode(currentVersionCode);
    }

    public static class Deserializer implements JsonDeserializer<SuccessBuildIdItem> {

        @Override
        public SuccessBuildIdItem deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) {
            try {
                var item = new SuccessBuildIdItem();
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
