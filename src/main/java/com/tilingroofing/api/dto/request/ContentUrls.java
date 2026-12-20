package com.tilingroofing.api.dto.request;

public final class ContentUrls {

    public static final String PATTERN = "^(https://|/)\\S*$";
    public static final String OPTIONAL_PATTERN = "^$|" + PATTERN;
    public static final String MESSAGE = "must be an https:// link or a site path starting with /";

    private ContentUrls() {
    }
}
