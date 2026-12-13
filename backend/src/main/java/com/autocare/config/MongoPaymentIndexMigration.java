package com.autocare.config;

import com.mongodb.client.MongoCollection;
import org.bson.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.data.mongodb.MongoDatabaseFactory;
import org.springframework.stereotype.Component;

@Component
public class MongoPaymentIndexMigration implements BeanPostProcessor {

    private static final Logger log = LoggerFactory.getLogger(MongoPaymentIndexMigration.class);

    @Override
    public Object postProcessAfterInitialization(Object bean, String beanName) throws BeansException {
        if (bean instanceof MongoDatabaseFactory factory) {
            try {
                MongoCollection<Document> col = factory.getMongoDatabase().getCollection("payments");
                for (Document idx : col.listIndexes()) {
                    String name = idx.getString("name");
                    Boolean sparse = idx.getBoolean("sparse", false);
                    if (("invoiceId".equals(name) || "invoiceId_1".equals(name)
                            || "orderId".equals(name) || "orderId_1".equals(name))
                            && !Boolean.TRUE.equals(sparse)) {
                        col.dropIndex(name);
                        log.info("Dropped non-sparse index '{}' on payments so sparse unique index applies.", name);
                    }
                }
            } catch (Exception ex) {
                log.debug("Payment index migration check skipped: {}", ex.getMessage());
            }
        }
        return bean;
    }
}
