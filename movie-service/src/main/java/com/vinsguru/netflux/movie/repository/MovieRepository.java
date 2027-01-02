package com.vinsguru.netflux.movie.repository;

import com.vinsguru.netflux.movie.entity.Movie;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MovieRepository extends JpaRepository<Movie, Long>, JpaSpecificationExecutor<Movie> {

    // Specification/JPQL cannot express a ranked intersection count across text[]
    // columns; native SQL is required per the ranking-query exception. A movie is
    // similar if it shares at least one genre or theme with the target; each shared
    // theme scores 2 and each shared genre scores 1. The target movie's genres and
    // themes are looked up inside the query itself (via a CTE), so the caller only
    // needs to pass id and limit.
    @Query(value = """
            WITH target AS (SELECT genres, themes FROM movie WHERE id = :id)
            SELECT m.*
            FROM movie m, target t
            WHERE m.id <> :id
              AND (m.genres && t.genres OR m.themes && t.themes)
            ORDER BY 2 * cardinality(ARRAY(SELECT UNNEST(m.themes) INTERSECT SELECT UNNEST(t.themes)))
                      + cardinality(ARRAY(SELECT UNNEST(m.genres) INTERSECT SELECT UNNEST(t.genres))) DESC,
                    m.vote_count DESC,
                    m.id ASC
            LIMIT :limit
            """, nativeQuery = true)
    List<Movie> findSimilarMovies(@Param("id") Long id, @Param("limit") int limit);

}
