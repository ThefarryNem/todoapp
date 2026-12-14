package todoapp;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;

public class AppContextLoader implements ServletContextListener {
	private final AppContext appContext;

	public AppContextLoader(AppContext appContext) {
		this.appContext = appContext;
	}

	@Override
	public void contextInitialized(ServletContextEvent servletContextEvent) {
		servletContextEvent.getServletContext().setAttribute("services", appContext);
	}
}
