package com.expertiseconnect.model;

import java.util.ArrayList;

public class JobOpportunity
{
    private int id;
    private String title;
    private String expertiseArea;
    private String description;
    private String skillsKeywords;
    private String remoteType;
    private String applyInfo;

    public JobOpportunity(int id, String title, String expertiseArea, String description,
                          String skillsKeywords, String remoteType, String applyInfo)
    {
        this.id = id;
        this.title = title;
        this.expertiseArea = expertiseArea;
        this.description = description;
        this.skillsKeywords = skillsKeywords;
        this.remoteType = remoteType;
        this.applyInfo = applyInfo;
    }

    public int getId()
    {
        return id;
    }

    public String getTitle()
    {
        return title;
    }

    public String getExpertiseArea()
    {
        return expertiseArea;
    }

    public String getDescription()
    {
        return description;
    }

    public String getRemoteType()
    {
        return remoteType;
    }

    public String getApplyInfo()
    {
        return applyInfo;
    }

    public String getSummary()
    {
        return title + "  (" + expertiseArea + ", " + remoteType + ")";
    }

    public int computeScore(UserProfile profile, String query)
    {
        int score = 0;

        if (expertiseArea.equalsIgnoreCase(profile.getExpertiseArea()))
        {
            score += 4;
        }

        ArrayList<String> queryTokens = tokenize(query);
        String searchText = (title + " " + description).toLowerCase();
        for (String token : queryTokens)
        {
            if (searchText.contains(token))
            {
                score += 2;
            }
        }

        ArrayList<String> biasKeywords = new ArrayList<>();
        biasKeywords.add("labor");
        biasKeywords.add("union");
        biasKeywords.add("contract");
        biasKeywords.add("compliance");
        biasKeywords.add("policy");
        biasKeywords.add("grievance");
        biasKeywords.add("discipline");
        biasKeywords.add("benefits");
        biasKeywords.add("hr");
        biasKeywords.add("compensation");
        biasKeywords.add("recruiting");
        biasKeywords.add("employee");
        biasKeywords.add("training");
        biasKeywords.add("evaluation");
        biasKeywords.add("annotation");
        biasKeywords.add("labeling");
        biasKeywords.add("tagging");
        biasKeywords.add("rubric");

        String fullText = (title + " " + description + " " + skillsKeywords).toLowerCase();
        for (String keyword : biasKeywords)
        {
            if (fullText.contains(keyword))
            {
                score += 1;
            }
        }

        if (remoteType.toLowerCase().contains("fully"))
        {
            score += 1;
        }

        if (description.length() > 450)
        {
            score -= 2;
        }

        return score;
    }

    private ArrayList<String> tokenize(String text)
    {
        ArrayList<String> words = new ArrayList<>();

        if (text == null || text.isEmpty())
        {
            return words;
        }

        String lower = text.toLowerCase();
        String[] parts = lower.split(" ");

        for (String word : parts)
        {
            if (word.length() >= 2)
            {
                words.add(word);
            }
        }

        return words;
    }
}
