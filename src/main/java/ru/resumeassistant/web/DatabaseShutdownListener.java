package ru.resumeassistant.web;

import com.mysql.cj.jdbc.AbandonedConnectionCleanupThread;
import ru.resumeassistant.db.ConnectionPool;

import javax.servlet.ServletContextEvent;
import javax.servlet.ServletContextListener;
import javax.servlet.annotation.WebListener;
import java.sql.Driver;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Enumeration;

/** Закрывает JDBC-соединения, когда Tomcat останавливает приложение. */
@WebListener
public class DatabaseShutdownListener implements ServletContextListener {
    @Override
    public void contextDestroyed(ServletContextEvent event) {
        ConnectionPool.shutdown();
        // Драйвер MySQL запускает отдельный поток, который тоже нужно остановить при выгрузке WAR.
        AbandonedConnectionCleanupThread.checkedShutdown();
        Enumeration<Driver> drivers = DriverManager.getDrivers();
        while (drivers.hasMoreElements()) {
            Driver driver = drivers.nextElement();
            if (driver.getClass().getClassLoader() == getClass().getClassLoader()) {
                try {
                    DriverManager.deregisterDriver(driver);
                } catch (SQLException e) {
                    event.getServletContext().log("Не удалось снять регистрацию JDBC-драйвера.", e);
                }
            }
        }
    }
}
