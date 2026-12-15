package pk.edu.cui.wah.studyhub.ui;

import javafx.application.HostServices;
import pk.edu.cui.wah.studyhub.model.Student;
import pk.edu.cui.wah.studyhub.model.Teacher;
import pk.edu.cui.wah.studyhub.model.User;
import pk.edu.cui.wah.studyhub.service.ServiceHub;

/** What every screen needs: the services, the logged-in user, and the navigator. */
public final class AppContext {
    public final ServiceHub hub;
    public final User user;
    public final HostServices host;
    public Navigator nav;

    public AppContext(ServiceHub hub, User user, HostServices host) {
        this.hub = hub;
        this.user = user;
        this.host = host;
    }

    public Student student() { return (Student) user; }
    public Teacher teacher() { return (Teacher) user; }
    public boolean isStudent() { return user instanceof Student; }
}
