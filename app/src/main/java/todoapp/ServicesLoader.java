package todoapp;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import todoapp.AppContext.Services;

public class ServicesLoader implements ServletContextListener {
	private final Services services;

	public ServicesLoader(Services appContext) {
		this.services = appContext;
	}

	@Override
	public void contextInitialized(ServletContextEvent servletContextEvent) {
		servletContextEvent.getServletContext().setAttribute("services", services);
	}
}
