package todoapp;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;

public class ContextLoader implements ServletContextListener {
	private final AppContext services;

	public ContextLoader(AppContext services) {
		this.services = services;
	}

	@Override
	public void contextInitialized(ServletContextEvent servletContextEvent) {
		servletContextEvent.getServletContext().setAttribute("services", services);
	}
}
