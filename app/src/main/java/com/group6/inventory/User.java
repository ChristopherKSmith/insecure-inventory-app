package com.group6.inventory;

/**
 * Represents non-sensitive user profile information.
 *
 * Authentication credentials are managed exclusively by Firebase Authentication and must
 * never be stored in this model.
 */
public class User {

    int id;
	String user_name;
	String user_email;

    public User() {
        super();
    }

    public User(int i, String name, String email) {
        super();
        this.id = i;
		this.user_name = name;
        this.user_email = email;
    }

    public User(String name, String email) {
		this.user_name = name;
		this.user_email = email;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

	public String getUserName() {
        return user_name;
    }

    public void setUserName(String name) {
        this.user_name = name;
    }

	public String getUserEmail() {
		return user_email;
	}

	public void setUserEmail(String email) {
		this.user_email = email;
	}
}
