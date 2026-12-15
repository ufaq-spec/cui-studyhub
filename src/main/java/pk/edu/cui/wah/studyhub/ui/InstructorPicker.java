package pk.edu.cui.wah.studyhub.ui;

import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import pk.edu.cui.wah.studyhub.model.Teacher;
import pk.edu.cui.wah.studyhub.service.ServiceHub;

import java.util.ArrayList;

/** "Which instructor do you want?" dialog. It is skipped when only 0 or 1 teacher teaches the course. */
public class InstructorPicker {

    /** Returns the chosen teacher id, "" for "decide later", or null if the student cancelled. */
    public static String choose(ServiceHub hub, String courseCode, String currentId) {
        ArrayList<Teacher> teachers = hub.catalog.instructorsFor(courseCode);
        if (teachers.isEmpty()) {
            UI.info("No instructor yet", "No teacher has claimed this subject yet. It is saved, and you can pick an instructor later.");
            return "";
        }
        if (teachers.size() == 1) return teachers.get(0).id;

        Dialog<String> d = new Dialog<>();
        d.setTitle("Choose your instructor");
        d.setHeaderText(courseCode + " - " + hub.catalog.find(courseCode).name
                + "\nSeveral teachers teach this subject. Whose Drive material do you want to follow?"
                + "\nYour name and Gmail will appear in that teacher's class list.");
        ToggleGroup group = new ToggleGroup();
        VBox box = new VBox(10);
        box.setPadding(new Insets(10));
        for (Teacher t : teachers) {
            RadioButton rb = new RadioButton(t.name + "   (" + t.gmail + ")   classes: " + hub.catalog.classLabels(t.id, courseCode));
            rb.setUserData(t.id);
            rb.setToggleGroup(group);
            if (t.id.equalsIgnoreCase(currentId)) rb.setSelected(true);
            box.getChildren().add(rb);
        }
        if (group.getSelectedToggle() == null) group.selectToggle(group.getToggles().get(0));
        d.getDialogPane().setContent(box);
        ButtonType later = new ButtonType("Decide later", ButtonBar.ButtonData.OTHER);
        d.getDialogPane().getButtonTypes().addAll(ButtonType.OK, later, ButtonType.CANCEL);
        d.setResultConverter(button -> {
            if (button == ButtonType.OK) return (String) group.getSelectedToggle().getUserData();
            return button == later ? "" : null;
        });
        return d.showAndWait().orElse(null);
    }
}
