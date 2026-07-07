CREATE TABLE device
(
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    sn VARCHAR(64),
    name VARCHAR(100),
    online INT,
    create_time DATETIME
);