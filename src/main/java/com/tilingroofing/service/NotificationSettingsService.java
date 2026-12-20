package com.tilingroofing.service;

public interface NotificationSettingsService {

    boolean isEmailEnabled();

    boolean setEmailEnabled(boolean enabled);
}
