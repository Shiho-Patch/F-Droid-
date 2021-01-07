package de.storchp.fdroidbuildstatus.model;

import android.content.Context;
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

    public static final int BUILD_FAILED_ICON = R.drawable.ic_error_outline_24px;

    private String error;

    public FailedBuildItem() {
        super();
        setStatusIcon(BUILD_FAILED_ICON);
    }

    private FailedBuildItem(final Parcel in) {
        super(in);
        error = in.readString();
        setStatusIcon(BUILD_FAILED_ICON);
    }

    private void setError(final String error) {
        this.error = error;
    }

    public String getError() {
        return error;
    }

    @Override
    public int describeContents() {
        return 0;
    }

    public void writeToParcel(final Parcel out, final int flags) {
        super.writeToParcel(out, flags);
        out.writeString(error);
    }

    public static final Parcelable.Creator<FailedBuildItem> CREATOR
            = new Parcelable.Creator<FailedBuildItem>() {
        public FailedBuildItem createFromParcel(final Parcel in) {
            return new FailedBuildItem(in);
        }

        public FailedBuildItem[] newArray(final int size) {
            return new FailedBuildItem[size];
        }
    };

    public String getFullVersion(final Context context) {
        return context.getString(R.string.failed_build_version) + getCurrentVersionCode();
    }

    public static class Deserializer implements JsonDeserializer<FailedBuildItem> {

        @Override
        public FailedBuildItem deserialize(final JsonElement json, final Type typeOfT, final JsonDeserializationContext context) {
            try {
                final FailedBuildItem item = new FailedBuildItem();
                if (json.isJsonArray()) {
                    final JsonArray elements = json.getAsJsonArray();
                    item.setId(elements.get(0).getAsString());
                    item.setCurrentVersionCode(elements.get(1).getAsString());
                    item.setError(elements.get(2).getAsString());
                }
                return item;
            } catch (final Exception e) {
                return null;
            }
        }
    }

}
