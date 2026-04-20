package com.expertiseconnect.db;

import com.expertiseconnect.model.JobOpportunity;
import com.expertiseconnect.model.UserProfile;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Date;

public class JobRepository
{
    private String dbUrl;

    public JobRepository(String dbFilePath)
    {
        this.dbUrl = "jdbc:sqlite:" + dbFilePath;
    }

    public void initDatabase()
    {
        try
        {
            Connection conn = DriverManager.getConnection(dbUrl);
            Statement st = conn.createStatement();

            String createJobsTable = "CREATE TABLE IF NOT EXISTS jobs (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "title TEXT NOT NULL, " +
                    "expertise_area TEXT NOT NULL, " +
                    "description TEXT NOT NULL, " +
                    "skills_keywords TEXT NOT NULL, " +
                    "remote_type TEXT NOT NULL, " +
                    "source TEXT NOT NULL, " +
                    "apply_info TEXT NOT NULL)";
            st.execute(createJobsTable);

            String createSavedTable = "CREATE TABLE IF NOT EXISTS saved_jobs (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "job_id INTEGER NOT NULL, " +
                    "saved_at TEXT NOT NULL, " +
                    "notes TEXT, " +
                    "FOREIGN KEY(job_id) REFERENCES jobs(id))";
            st.execute(createSavedTable);

            st.close();
            conn.close();
        }
        catch (SQLException e)
        {
            System.out.println("Database init failed: " + e.getMessage());
        }
    }

    public void seedIfEmpty()
    {
        if (countJobs() > 0)
        {
            return;
        }

        try
        {
            InputStream inputStream = getClass().getResourceAsStream("/jobs_seed.csv");
            BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream));

            String line = reader.readLine();

            while ((line = reader.readLine()) != null)
            {
                ArrayList<String> fields = parseCSVLine(line);

                if (fields.size() >= 8)
                {
                    String title = fields.get(1);
                    String expertiseArea = fields.get(2);
                    String description = fields.get(3);
                    String keywords = fields.get(4);
                    String remoteType = fields.get(5);
                    String source = fields.get(6);
                    String applyInfo = fields.get(7);

                    addJob(title, expertiseArea, description, keywords, remoteType, source, applyInfo);
                }
            }

            reader.close();
            System.out.println("Loaded jobs from CSV file.");
        }
        catch (Exception e)
        {
            System.out.println("Failed to load CSV: " + e.getMessage());
        }
    }

    private ArrayList<String> parseCSVLine(String line)
    {
        ArrayList<String> result = new ArrayList<>();

        String currentWord = "";
        boolean insideQuotes = false;

        int charIndex = 0;
        while (charIndex < line.length())
        {
            char thisChar = line.charAt(charIndex);

            if (thisChar == '"')
            {
                insideQuotes = !insideQuotes;
            }
            else if (thisChar == ',' && !insideQuotes)
            {
                result.add(currentWord);
                currentWord = "";
            }
            else
            {
                currentWord += thisChar;
            }

            charIndex++;
        }

        result.add(currentWord);

        return result;
    }

    private int countJobs()
    {
        int count = 0;
        try
        {
            Connection conn = DriverManager.getConnection(dbUrl);
            PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM jobs");
            ResultSet rs = ps.executeQuery();
            if (rs.next())
            {
                count = rs.getInt(1);
            }
            rs.close();
            ps.close();
            conn.close();
        }
        catch (SQLException e)
        {
            count = 0;
        }
        return count;
    }

    public ArrayList<String> getDistinctExpertiseAreas()
    {
        ArrayList<String> areas = new ArrayList<>();
        try
        {
            Connection conn = DriverManager.getConnection(dbUrl);
            PreparedStatement ps = conn.prepareStatement(
                "SELECT DISTINCT expertise_area FROM jobs ORDER BY expertise_area");
            ResultSet rs = ps.executeQuery();
            while (rs.next())
            {
                areas.add(rs.getString("expertise_area"));
            }
            rs.close();
            ps.close();
            conn.close();
        }
        catch (SQLException e)
        {
            System.out.println("Error getting expertise areas: " + e.getMessage());
        }
        return areas;
    }

    public void addJob(String title, String expertiseArea, String description,
                       String keywords, String remoteType, String source, String applyInfo)
    {
        try
        {
            Connection conn = DriverManager.getConnection(dbUrl);
            String sql = "INSERT INTO jobs(title, expertise_area, description, skills_keywords, remote_type, source, apply_info) VALUES(?,?,?,?,?,?,?)";
            PreparedStatement ps = conn.prepareStatement(sql);
            ps.setString(1, title);
            ps.setString(2, expertiseArea);
            ps.setString(3, description);
            ps.setString(4, keywords);
            ps.setString(5, remoteType);
            ps.setString(6, source);
            ps.setString(7, applyInfo);
            ps.executeUpdate();
            ps.close();
            conn.close();
        }
        catch (SQLException e)
        {
            System.out.println("Insert failed: " + e.getMessage());
        }
    }

    public ArrayList<JobOpportunity> getAllJobs()
    {
        ArrayList<JobOpportunity> jobs = new ArrayList<>();
        try
        {
            Connection conn = DriverManager.getConnection(dbUrl);
            String sql = "SELECT id, title, expertise_area, description, skills_keywords, remote_type, apply_info FROM jobs";
            PreparedStatement ps = conn.prepareStatement(sql);
            ResultSet rs = ps.executeQuery();

            while (rs.next())
            {
                JobOpportunity job = new JobOpportunity(
                        rs.getInt("id"),
                        rs.getString("title"),
                        rs.getString("expertise_area"),
                        rs.getString("description"),
                        rs.getString("skills_keywords"),
                        rs.getString("remote_type"),
                        rs.getString("apply_info")
                );
                jobs.add(job);
            }

            rs.close();
            ps.close();
            conn.close();
        }
        catch (SQLException e)
        {
            System.out.println("Read failed: " + e.getMessage());
        }
        return jobs;
    }

    public ArrayList<JobOpportunity> search(UserProfile profile, String query)
    {
        ArrayList<JobOpportunity> allJobs = getAllJobs();
        ArrayList<ScoredJob> scoredJobs = new ArrayList<>();

        for (JobOpportunity job : allJobs)
        {
            int score = job.computeScore(profile, query);

            if (score >= 3)
            {
                scoredJobs.add(new ScoredJob(job, score));
            }
        }

        for (int i = 0; i < scoredJobs.size() - 1; i++)
        {
            for (int j = 0; j < scoredJobs.size() - i - 1; j++)
            {
                if (scoredJobs.get(j).getScore() < scoredJobs.get(j + 1).getScore())
                {
                    ScoredJob temp = scoredJobs.get(j);
                    scoredJobs.set(j, scoredJobs.get(j + 1));
                    scoredJobs.set(j + 1, temp);
                }
            }
        }

        ArrayList<JobOpportunity> results = new ArrayList<>();
        for (ScoredJob scored : scoredJobs)
        {
            results.add(scored.getJob());
        }

        return results;
    }

    public void saveJob(int jobId, String notes)
    {
        try
        {
            Connection conn = DriverManager.getConnection(dbUrl);
            String sql = "INSERT INTO saved_jobs(job_id, saved_at, notes) VALUES(?,?,?)";
            PreparedStatement ps = conn.prepareStatement(sql);
            ps.setInt(1, jobId);
            ps.setString(2, new Date().toString());
            ps.setString(3, notes);
            ps.executeUpdate();
            ps.close();
            conn.close();
        }
        catch (SQLException e)
        {
            System.out.println("Save failed: " + e.getMessage());
        }
    }

    public ArrayList<JobOpportunity> getSavedJobs()
    {
        ArrayList<JobOpportunity> savedJobs = new ArrayList<>();
        try
        {
            Connection conn = DriverManager.getConnection(dbUrl);
            String sql = "SELECT j.id, j.title, j.expertise_area, j.description, j.skills_keywords, j.remote_type, j.apply_info " +
                    "FROM saved_jobs s JOIN jobs j ON s.job_id = j.id ORDER BY s.id DESC";
            PreparedStatement ps = conn.prepareStatement(sql);
            ResultSet rs = ps.executeQuery();

            while (rs.next())
            {
                JobOpportunity job = new JobOpportunity(
                        rs.getInt("id"),
                        rs.getString("title"),
                        rs.getString("expertise_area"),
                        rs.getString("description"),
                        rs.getString("skills_keywords"),
                        rs.getString("remote_type"),
                        rs.getString("apply_info")
                );
                savedJobs.add(job);
            }

            rs.close();
            ps.close();
            conn.close();
        }
        catch (SQLException e)
        {
            System.out.println("Saved read failed: " + e.getMessage());
        }
        return savedJobs;
    }


    private class ScoredJob
    {
        private JobOpportunity job;
        private int score;

        public ScoredJob(JobOpportunity job, int score)
        {
            this.job = job;
            this.score = score;
        }

        public JobOpportunity getJob()
        {
            return job;
        }

        public int getScore()
        {
            return score;
        }
    }
}
