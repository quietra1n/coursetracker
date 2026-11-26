package com.example.coursetracker.common.source;

import com.example.coursetracker.common.CourseQuery;
import com.example.coursetracker.common.CourseResponse;
import com.example.coursetracker.common.Topology;

/**
 * Контракт источника курсов. В catalog работает RestClient-реализация (ProviderClient),
 * в provider — @Primary RemoteCourseSource, который реально ходит во внешние платформы.
 */
public interface CourseSource {
    CourseResponse getCourses(CourseQuery query);

    Topology.ProviderTopology info();
}
