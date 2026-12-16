package todoapp.web.listener;

import java.util.logging.Logger;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import todoapp.AppContext.Services;

public class ServicesLoader implements ServletContextListener {
	private final Services services;

	public ServicesLoader(Services services) {
		this.services = services;
	}

	@Override
	public void contextInitialized(ServletContextEvent sce) {
		sce.getServletContext().setAttribute("services", services);
	}
}
