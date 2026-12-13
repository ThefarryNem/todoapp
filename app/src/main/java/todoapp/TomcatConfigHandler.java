package todoapp;

import java.io.File;

import org.apache.catalina.Context;
import org.apache.catalina.LifecycleException;
import org.apache.catalina.core.StandardContext;
import org.apache.catalina.startup.Tomcat;
import org.apache.catalina.webresources.DirResourceSet;
import org.apache.catalina.webresources.StandardRoot;

public class TomcatConfigHandler {
	public static void initTomcat(AppContext appContext) throws LifecycleException {
		var tomcat = new Tomcat();
		tomcat.setPort(8080);

		var webappDirectory = new File("src/main/webapp").getAbsolutePath();
		Context ctx = tomcat.addWebapp("", webappDirectory);

		// Resource root setup for compiled classes (still required)
		var classesDirectory = new File("build/classes/java/main");
		var resourcesRoot = new StandardRoot(ctx);
		resourcesRoot.addPreResources(new DirResourceSet(
				resourcesRoot,
				"/WEB-INF/classes",
				classesDirectory.getAbsolutePath(),
				"/"));
		ctx.setResources(resourcesRoot);

		ctx.setParentClassLoader(Thread.currentThread().getContextClassLoader());

		var loader = new ContextLoader(appContext); // your constructor
		((StandardContext) ctx).addApplicationEventListener(loader);

		tomcat.getConnector();
		tomcat.start();
		tomcat.getServer().await();
	}
}
