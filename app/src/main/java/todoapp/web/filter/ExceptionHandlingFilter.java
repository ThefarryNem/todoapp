package todoapp.web.filter;

import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import todoapp.persistence.transaction.TransactionException;

@WebFilter("/*")
public final class ExceptionHandlingFilter implements Filter {
	private static final Logger LOGGER = Logger.getLogger(ExceptionHandlingFilter.class.getName());

	@Override
	public void doFilter(
			ServletRequest request,
			ServletResponse response,
			FilterChain chain) throws IOException, ServletException {
		try {
			chain.doFilter(request, response);
		} catch (RuntimeException e) {
			LOGGER.log(Level.WARNING, "Request failed during a database operation", e);

			HttpServletResponse resp = (HttpServletResponse) response;
			if (!resp.isCommitted()) {
				resp.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
			}
		}

	}
}
