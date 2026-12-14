package com.moneytransfer.user;

/**
 * The user module's contract - its inbound port. The web adapter and other modules
 * (account) use only this interface, never the classes behind it.
 */
public interface UserApi {

    UserView register(String name, String email);

    /** @throws com.moneytransfer.shared.error.NotFoundException if there is no such user */
    UserView get(long userId);
}
