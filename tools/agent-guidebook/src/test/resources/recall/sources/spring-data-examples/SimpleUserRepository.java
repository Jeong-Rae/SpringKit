@Query("select u from User u where u.firstname = :firstname")
List<User> findByFirstname(String firstname);
