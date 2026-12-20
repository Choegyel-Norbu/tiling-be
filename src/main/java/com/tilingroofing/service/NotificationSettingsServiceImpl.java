package com.tilingroofing.service;

import com.tilingroofing.domain.entity.SiteSetting;
import com.tilingroofing.domain.repository.SiteSettingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationSettingsServiceImpl implements NotificationSettingsService {

    static final String EMAIL_ENABLED_KEY = "email_notifications_enabled";

    private final SiteSettingRepository siteSettingRepository;

    public NotificationSettingsServiceImpl(SiteSettingRepository siteSettingRepository) {
        this.siteSettingRepository = siteSettingRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isEmailEnabled() {
        return siteSettingRepository.findById(EMAIL_ENABLED_KEY)
                .map(setting -> !"false".equalsIgnoreCase(setting.getValue()))
                .orElse(true);
    }

    @Override
    @Transactional
    public boolean setEmailEnabled(boolean enabled) {
        siteSettingRepository.save(SiteSetting.builder().key(EMAIL_ENABLED_KEY).value(String.valueOf(enabled)).build());
        return enabled;
    }
}
