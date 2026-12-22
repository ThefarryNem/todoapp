package todoapp.web;

public final class Views {
	private Views() {
	}

	public static final String ERROR = "/WEB-INF/jsp/error.jsp";

	public static final String LOGIN = "/WEB-INF/jsp/auth/login.jsp";
	public static final String REGISTER = "/WEB-INF/jsp/auth/register.jsp";

	public static final String WORKSPACES = "/WEB-INF/jsp/workspaces/list.jsp";
	public static final String WORKSPACE_NEW = "/WEB-INF/jsp/workspaces/new.jsp";
	public static final String WORKSPACE_DETAIL = "/WEB-INF/jsp/workspaces/detail.jsp";

	public static final String MEMBERS = "/WEB-INF/jsp/workspaces/members/list.jsp";
	public static final String MEMBERS_INVITE = "/WEB-INF/jsp/workspaces/members/invite.jsp";

	public static final String NOTE_NEW = "/WEB-INF/jsp/workspaces/notes/new.jsp";
	public static final String NOTE_DETAIL = "/WEB-INF/jsp/workspaces/notes/detail.jsp";
	public static final String NOTE_EDIT = "/WEB-INF/jsp/workspaces/notes/edit.jsp";
}
