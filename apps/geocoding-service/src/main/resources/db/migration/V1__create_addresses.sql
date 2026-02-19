CREATE EXTENSION IF NOT EXISTS postgis;

CREATE TABLE IF NOT EXISTS addresses (
    id BIGSERIAL PRIMARY KEY,
    osm_id BIGINT,
    lat DOUBLE PRECISION NOT NULL,
    lng DOUBLE PRECISION NOT NULL,
    street VARCHAR(255),
    city VARCHAR(255),
    state VARCHAR(255),
    country VARCHAR(2) NOT NULL,
    postcode VARCHAR(20),
    formatted_address TEXT,
    geom GEOMETRY(Point, 4326) NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_addresses_geom ON addresses USING GIST(geom);
CREATE INDEX IF NOT EXISTS idx_addresses_city ON addresses USING btree(city);
CREATE INDEX IF NOT EXISTS idx_addresses_country ON addresses USING btree(country);

INSERT INTO addresses (lat, lng, street, city, state, country, postcode, formatted_address, geom)
VALUES
    (40.7128, -74.0060, 'Broadway', 'New York', 'NY', 'US', '10007', 'Broadway, New York, NY 10007, US', ST_SetSRID(ST_MakePoint(-74.0060, 40.7128), 4326)),
    (34.0522, -118.2437, 'Grand Ave', 'Los Angeles', 'CA', 'US', '90012', 'Grand Ave, Los Angeles, CA 90012, US', ST_SetSRID(ST_MakePoint(-118.2437, 34.0522), 4326)),
    (41.8781, -87.6298, 'State St', 'Chicago', 'IL', 'US', '60601', 'State St, Chicago, IL 60601, US', ST_SetSRID(ST_MakePoint(-87.6298, 41.8781), 4326)),
    (37.7749, -122.4194, 'Market St', 'San Francisco', 'CA', 'US', '94102', 'Market St, San Francisco, CA 94102, US', ST_SetSRID(ST_MakePoint(-122.4194, 37.7749), 4326)),
    (29.7604, -95.3698, 'Main St', 'Houston', 'TX', 'US', '77002', 'Main St, Houston, TX 77002, US', ST_SetSRID(ST_MakePoint(-95.3698, 29.7604), 4326)),
    (39.7392, -104.9903, '16th St', 'Denver', 'CO', 'US', '80202', '16th St, Denver, CO 80202, US', ST_SetSRID(ST_MakePoint(-104.9903, 39.7392), 4326)),
    (33.4484, -112.0740, 'Washington St', 'Phoenix', 'AZ', 'US', '85004', 'Washington St, Phoenix, AZ 85004, US', ST_SetSRID(ST_MakePoint(-112.0740, 33.4484), 4326)),
    (39.9526, -75.1652, 'Market St', 'Philadelphia', 'PA', 'US', '19103', 'Market St, Philadelphia, PA 19103, US', ST_SetSRID(ST_MakePoint(-75.1652, 39.9526), 4326)),
    (47.6062, -122.3321, 'Pike St', 'Seattle', 'WA', 'US', '98101', 'Pike St, Seattle, WA 98101, US', ST_SetSRID(ST_MakePoint(-122.3321, 47.6062), 4326)),
    (38.9072, -77.0369, 'Pennsylvania Ave', 'Washington', 'DC', 'US', '20004', 'Pennsylvania Ave, Washington, DC 20004, US', ST_SetSRID(ST_MakePoint(-77.0369, 38.9072), 4326)),
    (39.0997, -94.5786, 'Main St', 'Springfield', 'MO', 'US', '65806', 'Main St, Springfield, MO 65806, US', ST_SetSRID(ST_MakePoint(-94.5786, 39.0997), 4326)),
    (42.1015, -72.5898, 'Main St', 'Springfield', 'MA', 'US', '01103', 'Main St, Springfield, MA 01103, US', ST_SetSRID(ST_MakePoint(-72.5898, 42.1015), 4326))
;
