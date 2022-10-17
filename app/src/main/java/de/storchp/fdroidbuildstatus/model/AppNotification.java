package de.storchp.fdroidbuildstatus.model;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class AppNotification {

    String id;

    String versionCode;

}
