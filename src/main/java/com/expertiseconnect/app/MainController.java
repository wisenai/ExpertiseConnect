package com.expertiseconnect.app;

import com.expertiseconnect.db.JobRepository;
import com.expertiseconnect.model.JobOpportunity;
import com.expertiseconnect.model.UserProfile;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;

import java.io.File;
import java.util.ArrayList;

public class MainController
{
    @FXML
    private ComboBox<String> expertiseBox;
    @FXML
    private TextField searchField;
    @FXML
    private ComboBox<String> fontBox;
    @FXML
    private CheckBox contrastBox;
    @FXML
    private CheckBox remoteBox;

    @FXML
    private ListView<String> resultsList;
    @FXML
    private Label titleLabel;
    @FXML
    private TextArea detailsArea;
    @FXML
    private TextField notesField;
    @FXML
    private Label statusLabel;

    private UserProfile profile;
    private JobRepository repo;
    private ArrayList<JobOpportunity> currentResults;
    private JobOpportunity selected;

    @FXML
    public void initialize()
    {
        profile = new UserProfile();

        File dataDir = new File("data");
        if (!dataDir.exists())
        {
            dataDir.mkdirs();
        }
        String dbPath = "data/expertiseconnect.db";
        repo = new JobRepository(dbPath);
        repo.initDatabase();
        repo.seedIfEmpty();

        ArrayList<String> expertiseOptions = repo.getDistinctExpertiseAreas();
        expertiseBox.setItems(FXCollections.observableArrayList(expertiseOptions));
        if (expertiseOptions.size() > 0)
        {
            expertiseBox.setValue(expertiseOptions.get(0));
            profile.setExpertiseArea(expertiseOptions.get(0));
        }

        ArrayList<String> fontOptions = new ArrayList<>();
        fontOptions.add("Default (20)");
        fontOptions.add("Large (24)");
        fontOptions.add("XL (28)");
        fontOptions.add("XXL (32)");
        fontBox.setItems(FXCollections.observableArrayList(fontOptions));
        fontBox.setValue("Default (20)");

        runSearch("");
    }

    @FXML
    public void onExpertiseChanged()
    {
        String selectedExpertise = expertiseBox.getValue();
        profile.setExpertiseArea(selectedExpertise);
        runSearch(searchField.getText());
    }

    @FXML
    public void onFontChanged()
    {
        String fontValue = fontBox.getValue();
        int size = 20;

        if (fontValue.contains("24"))
        {
            size = 24;
        }
        else if (fontValue.contains("28"))
        {
            size = 28;
        }
        else if (fontValue.contains("32"))
        {
            size = 32;
        }

        profile.setFontSize(size);
        applyAccessibility();
    }

    @FXML
    public void onSearch()
    {
        String query = searchField.getText();
        runSearch(query);
    }

    @FXML
    public void onSelectResult()
    {
        int index = resultsList.getSelectionModel().getSelectedIndex();

        if (index < 0)
        {
            return;
        }
        if (currentResults == null)
        {
            return;
        }
        if (index >= currentResults.size())
        {
            return;
        }

        selected = currentResults.get(index);
        titleLabel.setText(selected.getSummary());
        detailsArea.setText(selected.getDescription() + "\n\nApply info:\n" + selected.getApplyInfo());
        statusLabel.setText("Selected: " + selected.getTitle());
    }

    @FXML
    public void onSaveJob()
    {
        if (selected == null)
        {
            statusLabel.setText("Select an opportunity first.");
            return;
        }

        repo.saveJob(selected.getId(), notesField.getText());
        notesField.clear();
        statusLabel.setText("Saved: " + selected.getTitle());
    }

    @FXML
    public void onOpenLink()
    {
        if (selected == null)
        {
            statusLabel.setText("Select an opportunity first.");
            return;
        }

        String applyInfo = selected.getApplyInfo();
        String url = applyInfo;

        if (applyInfo.contains("http"))
        {
            int start = applyInfo.indexOf("http");
            url = applyInfo.substring(start);
        }

        try
        {
            java.awt.Desktop.getDesktop().browse(new java.net.URI(url));
            statusLabel.setText("Opened link in browser.");
        }
        catch (Exception e)
        {
            statusLabel.setText("Could not open link: " + e.getMessage());
        }
    }

    @FXML
    public void onViewSaved()
    {
        ArrayList<JobOpportunity> saved = repo.getSavedJobs();
        currentResults = saved;

        ArrayList<String> summaries = new ArrayList<>();
        for (JobOpportunity job : saved)
        {
            summaries.add(job.getSummary());
        }

        resultsList.setItems(FXCollections.observableArrayList(summaries));
        statusLabel.setText("Showing saved opportunities (" + saved.size() + ").");
        selected = null;
        titleLabel.setText("Saved opportunities");
        detailsArea.clear();
    }

    @FXML
    public void onToggleContrast()
    {
        profile.setHighContrast(contrastBox.isSelected());
        applyAccessibility();
    }

    private void applyAccessibility()
    {
        if (resultsList.getScene() == null)
        {
            return;
        }

        int fontSize = profile.getFontSize();

        if (profile.isHighContrast())
        {
            String style = "-fx-font-size: " + fontSize + "px;" +
                    "-fx-base: #000000; -fx-control-inner-background: #000000; -fx-text-fill: #ffffff;";
            resultsList.getScene().getRoot().setStyle(style);
            statusLabel.setStyle("-fx-text-fill: white;");
        }
        else
        {
            String style = "-fx-font-size: " + fontSize + "px;";
            resultsList.getScene().getRoot().setStyle(style);
            statusLabel.setStyle("");
        }

        statusLabel.setText("Accessibility updated.");
    }

    private void runSearch(String query)
    {
        ArrayList<JobOpportunity> allResults = repo.search(profile, query);

        if (remoteBox.isSelected())
        {
            currentResults = new ArrayList<>();
            for (JobOpportunity job : allResults)
            {
                String remoteType = job.getRemoteType().toLowerCase();
                if (remoteType.contains("remote"))
                {
                    currentResults.add(job);
                }
            }
        }
        else
        {
            currentResults = allResults;
        }

        ArrayList<String> summaries = new ArrayList<>();
        for (JobOpportunity job : currentResults)
        {
            int score = job.computeScore(profile, searchField.getText());
            summaries.add("[" + score + "] " + job.getSummary());
        }

        resultsList.setItems(FXCollections.observableArrayList(summaries));
        statusLabel.setText("Found " + currentResults.size() + " result(s).");
        selected = null;
        titleLabel.setText("Select an opportunity from the left.");
        detailsArea.clear();
    }
}
