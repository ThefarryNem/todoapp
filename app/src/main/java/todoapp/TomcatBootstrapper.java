package todoapp;

import java.io.IOException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.apache.catalina.Context;
import org.apache.catalina.LifecycleException;
import org.apache.catalina.core.StandardContext;
import org.apache.catalina.loader.WebappLoader;
import org.apache.catalina.startup.ContextConfig;
import org.apache.catalina.startup.Tomcat;
import org.apache.catalina.webresources.DirResourceSet;
import org.apache.catalina.webresources.JarResourceSet;
import org.apache.catalina.webresources.StandardRoot;
import org.apache.tomcat.util.scan.StandardJarScanFilter;
import org.apache.tomcat.util.scan.StandardJarScanner;

import todoapp.web.listener.ServicesLoader;

public class TomcatBootstrapper {
	private static final Logger LOGGER = Logger.getLogger(TomcatBootstrapper.class.getName());

	public static void initTomcat(AppContext appContext, TomcatConfig tomcatConfig) throws LifecycleException {
		var tomcat = new Tomcat();
		tomcat.setPort(tomcatConfig.port());

		// try to create directory in project-root/build/tomcat
		Path base = Path.of(
				System.getProperty("project.root"),
				"build", "tomcat");

		Path docBase;
		try {
			docBase = Files.createDirectories(base.resolve("webapps").resolve("ROOT"));
		} catch (IOException e) {
			LOGGER.log(Level.SEVERE, "Failed to create Tomcat docBase under " + base, e);
			throw new IllegalStateException("Failed to create Tomcat docBase under " + base, e);
		}
		tomcat.setBaseDir(base.toString());

		Context ctx = tomcat.addContext("", docBase.toString());

		StandardJarScanner scanner = (StandardJarScanner) ctx.getJarScanner();
		StandardJarScanFilter filter = (StandardJarScanFilter) scanner.getJarScanFilter();

		String extraTldSkips = String.join(",",
				"postgresql-*.jar",
				"tomcat-annotations-api-*.jar",
				"tomcat-embed-jasper-*.jar",
				"tomcat-embed-core-*.jar",
				"jakarta.servlet.jsp.jstl-api-*.jar",
				"jakarta.servlet-api-*.jar",
				"tomlj-*.jar",
				"dotenv-java-*.jar",
				"checker-qual-*.jar",
				"tomcat-embed-el-*.jar",
				"ecj-*.jar",
				"jakarta.el-api-*.jar");

		String existingTldSkips = filter.getTldSkip();
		filter.setTldSkip(
				existingTldSkips == null || existingTldSkips.isBlank()
						? extraTldSkips
						: existingTldSkips + "," + extraTldSkips);

		var resourcesRoot = new StandardRoot(ctx);
		var classLoader = Thread.currentThread().getContextClassLoader();

		// 1. Mount application classes/resources at /WEB-INF/classes.
		// Dev: file:/.../build/classes/java/main/
		// JAR: jar:file:/.../app.jar!/
		URL classesUrl = classLoader.getResource("");
		if (classesUrl == null) {
			throw new IllegalStateException("Classpath root not found on context classloader");
		}

		LOGGER.log(Level.INFO, "Tomcat classes={0}", classesUrl);

		try {
			mountResourceSet(resourcesRoot, "/WEB-INF/classes", classesUrl, "/");
		} catch (Exception e) {
			throw new IllegalStateException("Failed to mount classes from " + classesUrl, e);
		}

		// 2. Mount static webapp content at the context root.
		URL webappUrl = classLoader.getResource("webapp/");
		if (webappUrl != null) {
			LOGGER.log(Level.INFO, "Tomcat webapp={0}", webappUrl);
			try {
				mountResourceSet(resourcesRoot, "/", webappUrl, "/");
			} catch (Exception e) {
				throw new IllegalStateException("Failed to mount webapp from " + webappUrl, e);
			}
		} else {
			LOGGER.warning("No webapp/ directory on classpath; static content will not be served");
		}

		ctx.setResources(resourcesRoot);
		ctx.setParentClassLoader(classLoader);

		// addContext() does not install Tomcat's default web.xml (DefaultServlet,
		// welcome files, JSP servlet). initWebappDefaults() supplies those, and
		// ContextConfig parses our own WEB-INF/web.xml.
		Tomcat.initWebappDefaults(ctx);
		ctx.addLifecycleListener(new ContextConfig());

		var loader = new ServicesLoader(appContext.services());
		((StandardContext) ctx).addApplicationLifecycleListener(loader);

		var webappLoader = new WebappLoader();
		webappLoader.setDelegate(true);
		ctx.setLoader(webappLoader);

		tomcat.getConnector();

		try {
			tomcat.start();
		} catch (LifecycleException e) {
			LOGGER.log(Level.SEVERE, "Failed to start Tomcat on port " + tomcatConfig.port(), e);
			try {
				tomcat.destroy();
			} catch (LifecycleException ignored) {
			}
			throw e;
		}

		LOGGER.log(Level.INFO, "HTTP server started on port {0,number,#}",
				tomcat.getConnector().getLocalPort());

		tomcat.getServer().await();

		LOGGER.info("HTTP server stopped");
	}

	private static void mountResourceSet(
			StandardRoot root, String webAppMount, URL url, String internalPath) throws Exception {
		var uri = url.toURI();
		if ("jar".equals(uri.getScheme())) {
			// Extract the raw filesystem path to the JAR file from the jar: URL
			String jarPath = uri.getSchemeSpecificPart();

			// strip it of 'file:' prefix and !/ postfix
			// 'file:/path/to/app.jar!/' -> '/path/to/app.jar'
			jarPath = jarPath.substring(jarPath.indexOf(":") + 1, jarPath.indexOf("!"));

			root.addPreResources(new JarResourceSet(root, webAppMount, jarPath, internalPath));
		} else {
			root.addPreResources(new DirResourceSet(root, webAppMount, uri.getPath(), internalPath));
		}
	}
}
