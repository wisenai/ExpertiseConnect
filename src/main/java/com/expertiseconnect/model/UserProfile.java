package com.expertiseconnect.model;

public class UserProfile
{
    private String expertiseArea;
    private int fontSize;
    private boolean highContrast;

    public UserProfile()
    {
        this.expertiseArea = "HR";
        this.fontSize = 20;
        this.highContrast = false;
    }

    public String getExpertiseArea()
    {
        return expertiseArea;
    }

    public void setExpertiseArea(String expertiseArea)
    {
        this.expertiseArea = expertiseArea;
    }

    public int getFontSize()
    {
        return fontSize;
    }

    public void setFontSize(int fontSize)
    {
        this.fontSize = fontSize;
    }

    public boolean isHighContrast()
    {
        return highContrast;
    }

    public void setHighContrast(boolean highContrast)
    {
        this.highContrast = highContrast;
    }
}
