package todoapp;

import java.io.File;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.apache.catalina.Context;
import org.apache.catalina.LifecycleException;
import org.apache.catalina.core.StandardContext;
import org.apache.catalina.startup.Tomcat;
import org.apache.catalina.webresources.DirResourceSet;
import org.apache.catalina.webresources.StandardRoot;

public class TomcatBootstrapper {
	private static final Logger LOGGER = Logger.getLogger(TomcatBootstrapper.class.getName());

	public static void initTomcat(AppContext appContext, TomcatConfig tomcatConfig) throws LifecycleException {
		var tomcat = new Tomcat();
		tomcat.setPort(tomcatConfig.port());

		var webappDirectory = new File("src/main/webapp").getAbsolutePath();
		var classesDirectory = new File("build/classes/java/main");

		LOGGER.log(Level.INFO, "Tomcat webapp={0}, classes={1}",
				new Object[] { webappDirectory, classesDirectory });

		Context ctx = tomcat.addWebapp("", webappDirectory);

		var resourcesRoot = new StandardRoot(ctx);
		resourcesRoot.addPreResources(new DirResourceSet(
				resourcesRoot,
				"/WEB-INF/classes",
				classesDirectory.getAbsolutePath(),
				"/"));
		ctx.setResources(resourcesRoot);

		ctx.setParentClassLoader(Thread.currentThread().getContextClassLoader());

		var loader = new ServicesLoader(appContext.services());
		((StandardContext) ctx).addApplicationEventListener(loader);

		tomcat.getConnector();

		try {
			tomcat.start();
		} catch (LifecycleException e) {
			LOGGER.log(Level.SEVERE,
					"Failed to start Tomcat (webapp=" + webappDirectory + ", classes=" + classesDirectory + ")", e);
			try {
				tomcat.destroy();
			} catch (LifecycleException ignored) {
			}
			throw e;
		}

		LOGGER.log(Level.INFO, "HTTP server started on port {0, number,#}",
				tomcat.getConnector().getLocalPort());

		tomcat.getServer().await();

		LOGGER.info("HTTP server stopped");
	}
}
