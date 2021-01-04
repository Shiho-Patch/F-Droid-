package de.storchp.fdroidbuildstatus.model;

import android.os.Parcel;
import android.os.Parcelable;

import com.google.gson.JsonArray;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.annotations.JsonAdapter;

import java.lang.reflect.Type;

import de.storchp.fdroidbuildstatus.R;

@JsonAdapter(FailedBuildItem.Deserializer.class)
public class FailedBuildItem extends BuildItem {

    private String error;

    private void setError(String error) {
        this.error = error;
    }

    public String getError() {
        return error;
    }

    public static class Deserializer implements JsonDeserializer<FailedBuildItem> {

        @Override
        public FailedBuildItem deserialize(final JsonElement json, final Type typeOfT, final JsonDeserializationContext context) {
            try {
                FailedBuildItem item = new FailedBuildItem();
                if (json.isJsonArray()) {
                    JsonArray elements = json.getAsJsonArray();
                    item.setAutoName("");
                    item.setId(elements.get(0).getAsString());
                    item.setCurrentVersionCode(elements.get(1).getAsString());
                    item.setError(elements.get(2).getAsString());
                    item.setStatusIcon(R.drawable.ic_error_outline_24px);
                }
                return item;
            } catch (final Exception e) {
                return null;
            }
        }
    }

    @Override
    public int describeContents() {
        return 0;
    }

    public void writeToParcel(Parcel out, int flags) {
        super.writeToParcel(out, flags);
        out.writeString(error);
    }

    public static final Parcelable.Creator<FailedBuildItem> CREATOR
            = new Parcelable.Creator<FailedBuildItem>() {
        public FailedBuildItem createFromParcel(Parcel in) {
            return new FailedBuildItem(in);
        }

        public FailedBuildItem[] newArray(int size) {
            return new FailedBuildItem[size];
        }
    };

    public FailedBuildItem() {
        super();
    }

    private FailedBuildItem(Parcel in) {
        super(in);
        error = in.readString();
    }

}
